package com.nexvora.mailai.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.ModelDownloadStatusType
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerUiState
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import com.nexvora.mailai.ai.AiEngine
import com.nexvora.mailai.ai.AiException
import com.nexvora.mailai.ai.DraftResult
import com.nexvora.mailai.ai.EmailDraftingService
import com.nexvora.mailai.ai.MailAiTask
import com.nexvora.mailai.ai.ModelLanguages
import com.nexvora.mailai.ai.ReplyResult
import com.nexvora.mailai.ai.RewriteService
import com.nexvora.mailai.ai.SmartReplyService
import com.nexvora.mailai.ai.SummarizationService
import com.nexvora.mailai.ai.SummaryResult
import com.nexvora.mailai.ai.TranslationService
import com.nexvora.mailai.data.db.EmailDraft
import com.nexvora.mailai.data.prefs.MailPreferences
import com.nexvora.mailai.data.prefs.MailSettings
import com.nexvora.mailai.data.repo.MailRepository
import com.nexvora.mailai.domain.HistoryType
import com.nexvora.mailai.domain.OutLang
import com.nexvora.mailai.domain.RewriteMode
import com.nexvora.mailai.domain.SummaryLength
import com.nexvora.mailai.domain.Tone
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State of one AI operation, shared by all tool screens. */
data class OpState<T>(
  val running: Boolean = false,
  val partial: String = "",
  val result: T? = null,
  val error: String? = null,
  val truncated: Boolean = false,
  val warning: String? = null,
)

/** Text carried from one screen into a tool (templates, history "Edit", shared text). */
data class Prefill(val target: String, val primary: String, val secondary: String = "", val extra: String = "")

@HiltViewModel
class MailAiViewModel
@Inject
constructor(
  @ApplicationContext private val context: Context,
  val repo: MailRepository,
  val prefs: MailPreferences,
) : ViewModel() {

  val settings: StateFlow<MailSettings> =
    prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, MailSettings())

  // ---- Binding to the reused Gallery model-management layer --------------------------------
  private var mm: ModelManagerViewModel? = null
  private var engine: AiEngine? = null
  private var drafting: EmailDraftingService? = null
  private var summarizing: SummarizationService? = null
  private var replying: SmartReplyService? = null
  private var rewriting: RewriteService? = null
  private var translating: TranslationService? = null

  fun bind(manager: ModelManagerViewModel) {
    if (mm === manager) return
    mm = manager
    val e = AiEngine(context, manager)
    engine = e
    drafting = EmailDraftingService(e)
    summarizing = SummarizationService(e)
    replying = SmartReplyService(e)
    rewriting = RewriteService(e)
    translating = TranslationService(e)
  }

  /** The model to use: the user's active choice if it is downloaded, else null. */
  fun activeModel(ui: ModelManagerUiState, s: MailSettings = settings.value): Model? {
    val models = mailModels(ui)
    val chosen = models.firstOrNull { it.name == s.activeModel }
    if (chosen != null && isReady(ui, chosen)) return chosen
    return null
  }

  fun mailModels(ui: ModelManagerUiState): List<Model> =
    ui.tasks.firstOrNull { it.id == MailAiTask.TASK_ID }?.models?.toList().orEmpty()

  fun isReady(ui: ModelManagerUiState, model: Model): Boolean =
    ui.modelDownloadStatus[model.name]?.status == ModelDownloadStatusType.SUCCEEDED

  /** Makes [model] the active model and frees memory held by any other loaded model. */
  fun activate(model: Model, ui: ModelManagerUiState) {
    viewModelScope.launch {
      prefs.setActiveModel(model.name)
      val manager = mm ?: return@launch
      val task = manager.getTaskById(MailAiTask.TASK_ID) ?: return@launch
      mailModels(ui).filter { it.name != model.name && it.instance != null }.forEach {
        manager.cleanupModel(context = context, task = task, model = it)
      }
    }
  }

  fun clearActiveModel() { viewModelScope.launch { prefs.setActiveModel("") } }

  // ---- Prefill -----------------------------------------------------------------------------
  private val _prefill = MutableStateFlow<Prefill?>(null)
  val prefill: StateFlow<Prefill?> = _prefill.asStateFlow()

  fun setPrefill(p: Prefill) { _prefill.value = p }

  fun consumePrefill(target: String): Prefill? {
    val p = _prefill.value
    return if (p != null && p.target == target) { _prefill.value = null; p } else null
  }

  // ---- Operations --------------------------------------------------------------------------
  private val _draft = MutableStateFlow(OpState<DraftResult>())
  val draft: StateFlow<OpState<DraftResult>> = _draft.asStateFlow()
  private val _summary = MutableStateFlow(OpState<SummaryResult>())
  val summary: StateFlow<OpState<SummaryResult>> = _summary.asStateFlow()
  private val _reply = MutableStateFlow(OpState<ReplyResult>())
  val reply: StateFlow<OpState<ReplyResult>> = _reply.asStateFlow()
  private val _rewrite = MutableStateFlow(OpState<String>())
  val rewrite: StateFlow<OpState<String>> = _rewrite.asStateFlow()
  private val _translation = MutableStateFlow(OpState<String>())
  val translation: StateFlow<OpState<String>> = _translation.asStateFlow()

  private val jobs = HashMap<String, Job>()

  private fun <T> launchOp(
    key: String,
    state: MutableStateFlow<OpState<T>>,
    model: Model?,
    warning: String? = null,
    block: suspend (Model) -> Pair<T, Boolean>,
    onSuccess: suspend (T, Model) -> Unit,
  ) {
    jobs[key]?.cancel()
    if (model == null) {
      state.value = OpState(error = "No AI model is active. Open Model Center, download a model and tap Use.")
      return
    }
    state.value = OpState(running = true, warning = warning)
    jobs[key] =
      viewModelScope.launch {
        try {
          val (value, truncated) = block(model)
          state.value = OpState(result = value, truncated = truncated, warning = warning)
          onSuccess(value, model)
        } catch (c: CancellationException) {
          state.update { it.copy(running = false, partial = "") }
          throw c
        } catch (e: AiException) {
          state.value = OpState(error = e.userMessage, warning = warning)
        } catch (t: OutOfMemoryError) {
          state.value = OpState(error = "Out of memory. Close other apps or choose a smaller model.")
        } catch (t: Throwable) {
          state.value = OpState(error = "Something went wrong while generating. Please try again.")
        }
      }
  }

  fun cancel(key: String, model: Model?) {
    jobs[key]?.cancel()
    model?.let { engine?.stop(it) }
  }

  fun generateDraft(
    model: Model?, recipient: String, subject: String, purpose: String, details: String, tone: Tone, lang: OutLang,
  ) {
    val svc = drafting ?: return
    launchOp(
      "draft", _draft, model,
      block = { m ->
        val g = svc.draft(m, recipient, subject, purpose, details, tone, lang) { p -> _draft.update { it.copy(partial = p) } }
        g.value to g.inputTruncated
      },
      onSuccess = { r, m ->
        repo.addHistory(HistoryType.DRAFT, r.subject.ifBlank { purpose }, "$purpose\n$details".trim(), "${r.subject}\n\n${r.body}", m.name)
      },
    )
  }

  fun clearDraft() { jobs["draft"]?.cancel(); _draft.value = OpState() }

  fun summarize(model: Model?, email: String, length: SummaryLength, lang: OutLang) {
    val svc = summarizing ?: return
    launchOp(
      "summary", _summary, model,
      block = { m ->
        val g = svc.summarize(m, email, length, lang) { p -> _summary.update { it.copy(partial = p) } }
        g.value to g.inputTruncated
      },
      onSuccess = { r, m -> repo.addHistory(HistoryType.SUMMARY, r.shortSummary.take(60), email, r.raw, m.name) },
    )
  }

  fun generateReplies(model: Model?, email: String, context: String, intent: String, lang: OutLang) {
    val svc = replying ?: return
    launchOp(
      "reply", _reply, model,
      block = { m ->
        val g = svc.replies(m, email, context, intent, lang) { p -> _reply.update { it.copy(partial = p) } }
        g.value to g.inputTruncated
      },
      onSuccess = { r, m ->
        repo.addHistory(
          HistoryType.REPLY, email.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty(), email,
          "PROFESSIONAL REPLY:\n${r.professional}\n\nFRIENDLY REPLY:\n${r.friendly}\n\nSHORT REPLY:\n${r.short}", m.name,
        )
      },
    )
  }

  fun rewriteText(model: Model?, text: String, mode: RewriteMode, lang: OutLang) {
    val svc = rewriting ?: return
    launchOp(
      "rewrite", _rewrite, model,
      block = { m ->
        val g = svc.rewrite(m, text, mode, lang) { p -> _rewrite.update { it.copy(partial = p) } }
        g.value to g.inputTruncated
      },
      onSuccess = { r, m -> repo.addHistory(HistoryType.REWRITE, "${mode.label}: ${text.take(40)}", text, r, m.name) },
    )
  }

  fun translate(model: Model?, text: String, from: String?, to: String) {
    val svc = translating ?: return
    val warn =
      model?.let { m -> ModelLanguages.warning(m.name, to) ?: from?.let { ModelLanguages.warning(m.name, it) } }
    launchOp(
      "translation", _translation, model, warning = warn,
      block = { m ->
        val g = svc.translate(m, text, from, to) { p -> _translation.update { it.copy(partial = p) } }
        g.value to g.inputTruncated
      },
      onSuccess = { r, m -> repo.addHistory(HistoryType.TRANSLATION, "${from ?: "Auto"} to $to", text, r, m.name) },
    )
  }

  fun resetOp(key: String) {
    jobs[key]?.cancel()
    when (key) {
      "summary" -> _summary.value = OpState()
      "reply" -> _reply.value = OpState()
      "rewrite" -> _rewrite.value = OpState()
      "translation" -> _translation.value = OpState()
      "draft" -> _draft.value = OpState()
    }
  }

  // ---- Drafts ------------------------------------------------------------------------------
  fun saveDraft(d: EmailDraft, onSaved: (Long) -> Unit = {}) {
    viewModelScope.launch { onSaved(repo.saveDraft(d)) }
  }

  suspend fun loadDraft(id: Long): EmailDraft? = repo.draft(id)

  fun deleteDraft(id: Long) { viewModelScope.launch { repo.deleteDraft(id) } }

  // ---- Templates ---------------------------------------------------------------------------
  fun saveTemplate(t: com.nexvora.mailai.data.db.SavedTemplate) { viewModelScope.launch { repo.saveTemplate(t) } }

  fun deleteTemplate(id: Long) { viewModelScope.launch { repo.deleteTemplate(id) } }

  // ---- Data management ---------------------------------------------------------------------
  fun clearHistory() { viewModelScope.launch { repo.clearHistory() } }

  fun deleteHistory(id: Long) { viewModelScope.launch { repo.deleteHistory(id) } }

  fun wipeAllData() { viewModelScope.launch { repo.wipeAll() } }

  fun setTheme(v: String) { viewModelScope.launch { prefs.setTheme(v) } }
  fun setTone(v: Tone) { viewModelScope.launch { prefs.setTone(v) } }
  fun setOutLang(v: OutLang) { viewModelScope.launch { prefs.setOutLang(v) } }
  fun setUserName(v: String) { viewModelScope.launch { prefs.setUserName(v) } }
  fun finishOnboarding() { viewModelScope.launch { prefs.setOnboardingDone() } }
}
