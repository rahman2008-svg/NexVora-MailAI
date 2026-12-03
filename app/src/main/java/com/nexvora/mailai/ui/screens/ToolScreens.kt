@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.nexvora.mailai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexvora.mailai.ai.ModelLanguages
import com.nexvora.mailai.data.db.EmailDraft
import com.nexvora.mailai.domain.OutLang
import com.nexvora.mailai.domain.RewriteMode
import com.nexvora.mailai.domain.SummaryLength
import com.nexvora.mailai.domain.Tone
import com.nexvora.mailai.ui.MailAiViewModel
import com.nexvora.mailai.ui.OpState
import com.nexvora.mailai.ui.components.Banner
import com.nexvora.mailai.ui.components.GlassCard
import com.nexvora.mailai.ui.components.GradientButton
import com.nexvora.mailai.ui.components.NoModelBanner
import com.nexvora.mailai.ui.components.NxChip
import com.nexvora.mailai.ui.components.NxField
import com.nexvora.mailai.ui.components.ResultCard
import com.nexvora.mailai.ui.components.SectionLabel
import com.nexvora.mailai.ui.components.SoftButton
import com.nexvora.mailai.ui.components.ToolTopBar
import com.nexvora.mailai.ui.components.copyToClipboard
import com.nexvora.mailai.ui.components.shareText
import com.nexvora.mailai.ui.components.wordCount
import com.nexvora.mailai.ui.nav.NavActions
import com.nexvora.mailai.ui.nav.Routes
import com.nexvora.mailai.ui.nav.rememberActiveModel
import com.nexvora.mailai.ui.theme.LocalNx
import com.nexvora.mailai.ui.theme.Nx

/** Progress, streaming text, errors and notices for one AI operation. */
@Composable
private fun RunStatus(op: OpState<*>, onStop: () -> Unit) {
  val c = LocalNx.current
  op.warning?.let { Banner(it, modifier = Modifier.padding(top = 8.dp)) }
  op.error?.let { Banner(it, error = true, modifier = Modifier.padding(top = 8.dp)) }
  if (op.truncated && !op.running) {
    Banner("Your text was longer than this model can read, so only the first part was used. A larger model handles longer emails.", modifier = Modifier.padding(top = 8.dp))
  }
  if (op.running) {
    GlassCard(Modifier.fillMaxWidth().padding(top = 12.dp)) {
      Text(if (op.partial.isBlank()) "Loading model and thinking…" else "Generating…", color = Nx.Cyan, fontSize = 13.sp)
      if (op.partial.isNotBlank()) Text(op.partial, color = c.text, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
      SoftButton("Stop", onStop, Modifier.padding(top = 10.dp).fillMaxWidth(), icon = Icons.Filled.Stop)
    }
  }
}

@Composable
private fun ToneChips(selected: Tone, onSelect: (Tone) -> Unit) {
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Tone.entries.forEach { NxChip(it.label, it == selected, { onSelect(it) }) }
  }
}

@Composable
private fun LangChips(selected: OutLang, onSelect: (OutLang) -> Unit) {
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    OutLang.entries.forEach { NxChip(it.label, it == selected, { onSelect(it) }) }
  }
}

// ------------------------------------------------------------------------------------------------
// Email Drafting
// ------------------------------------------------------------------------------------------------
@Composable
fun DraftScreen(vm: MailAiViewModel, nav: NavActions) {
  val ctx = LocalContext.current
  val settings by vm.settings.collectAsStateWithLifecycle()
  val model = rememberActiveModel(vm)
  val op by vm.draft.collectAsStateWithLifecycle()
  var to by rememberSaveable { mutableStateOf("") }
  var subject by rememberSaveable { mutableStateOf("") }
  var purpose by rememberSaveable { mutableStateOf("") }
  var details by rememberSaveable { mutableStateOf("") }
  var tone by rememberSaveable { mutableStateOf<Tone?>(null) }
  var lang by rememberSaveable { mutableStateOf<OutLang?>(null) }
  var savedId by rememberSaveable { mutableStateOf(0L) }
  var savedMsg by rememberSaveable { mutableStateOf(false) }
  val effTone = tone ?: settings.defaultTone
  val effLang = lang ?: settings.defaultOutLang

  LaunchedEffect(Unit) {
    vm.consumePrefill("draft")?.let { purpose = it.primary; subject = it.secondary; savedId = 0 }
  }

  fun generate() { savedMsg = false; savedId = 0; vm.generateDraft(model, to, subject, purpose, details, effTone, effLang) }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("Email Drafting", "Create professional emails with AI", nav.back)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (model == null) NoModelBanner({ nav.go(Routes.MODELS) })
      NxField(to, { to = it }, "example@email.com", label = "To (optional)", leading = Icons.Filled.Email)
      NxField(subject, { subject = it }, "Enter subject…", label = "Subject (optional)", leading = Icons.Filled.Label)
      NxField(purpose, { purpose = it }, "Write a request email for leave application…", label = "Email purpose", minLines = 3)
      NxField(details, { details = it }, "Names, dates, tone details, anything the email must include…", label = "Detailed instructions (optional)", minLines = 3)
      SectionLabel("Tone"); ToneChips(effTone) { tone = it }
      SectionLabel("Language"); LangChips(effLang) { lang = it }
      GradientButton("Generate Email", ::generate, Modifier.fillMaxWidth().padding(top = 6.dp), icon = Icons.Filled.AutoAwesome, enabled = !op.running && purpose.isNotBlank())
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SoftButton("Regenerate", ::generate, Modifier.weight(1f), Icons.Filled.Refresh, enabled = !op.running && purpose.isNotBlank() && op.result != null)
        SoftButton("Clear", { to = ""; subject = ""; purpose = ""; details = ""; savedMsg = false; savedId = 0; vm.clearDraft() }, Modifier.weight(1f), Icons.Filled.Delete)
      }
      RunStatus(op) { vm.cancel("draft", model) }
      op.result?.let { r ->
        val full = if (r.subject.isBlank()) r.body else "Subject: ${r.subject}\n\n${r.body}"
        ResultCard("Generated Email", full)
        fun save(after: (Long) -> Unit) {
          vm.saveDraft(EmailDraft(id = savedId, recipient = to, subject = r.subject, body = r.body, tone = effTone.name, language = effLang.name)) { id ->
            savedId = id; savedMsg = true; after(id)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          SoftButton("Copy", { copyToClipboard(ctx, full) }, Modifier.weight(1f), Icons.Filled.ContentCopy)
          SoftButton("Share", { shareText(ctx, r.body, r.subject.ifBlank { null }) }, Modifier.weight(1f), Icons.Filled.Share)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          SoftButton("Save Draft", { save {} }, Modifier.weight(1f), Icons.Filled.Save)
          SoftButton("Edit", { save { nav.go(Routes.editor(it)) } }, Modifier.weight(1f), Icons.Filled.Edit)
        }
        if (savedMsg) Banner("Draft saved on this device.", modifier = Modifier)
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

// ------------------------------------------------------------------------------------------------
// Summarizer
// ------------------------------------------------------------------------------------------------
@Composable
fun SummarizerScreen(vm: MailAiViewModel, nav: NavActions) {
  val settings by vm.settings.collectAsStateWithLifecycle()
  val model = rememberActiveModel(vm)
  val op by vm.summary.collectAsStateWithLifecycle()
  val clipboard = LocalClipboardManager.current
  var email by rememberSaveable { mutableStateOf("") }
  var length by rememberSaveable { mutableStateOf(SummaryLength.MEDIUM) }
  var lang by rememberSaveable { mutableStateOf<OutLang?>(null) }
  val effLang = lang ?: OutLang.AUTO
  LaunchedEffect(Unit) { vm.consumePrefill("summarize")?.let { email = it.primary } }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("Summarizer", "Get key points from long emails", nav.back)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (model == null) NoModelBanner({ nav.go(Routes.MODELS) })
      NxField(email, { email = it }, "Paste the email here, or share text into MailAI from another app…", label = "Original email", minLines = 6, maxLines = 14)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SoftButton("Paste", { clipboard.getText()?.text?.let { email = it } }, Modifier.weight(1f), Icons.Filled.ContentPaste)
        SoftButton("Clear", { email = ""; vm.resetOp("summary") }, Modifier.weight(1f), Icons.Filled.Delete)
      }
      Text("${wordCount(email)} words · ${email.length} characters", color = LocalNx.current.textDim, fontSize = 12.sp)
      SectionLabel("Summary length")
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { SummaryLength.entries.forEach { NxChip(it.label, it == length, { length = it }) } }
      SectionLabel("Output language")
      LangChips(effLang) { lang = it }
      GradientButton("Summarize", { vm.summarize(model, email, length, effLang) }, Modifier.fillMaxWidth().padding(top = 6.dp), icon = Icons.Filled.AutoAwesome, enabled = !op.running && email.isNotBlank())
      RunStatus(op) { vm.cancel("summary", model) }
      op.result?.let { r ->
        if (r.shortSummary.isNotBlank()) ResultCard("Short Summary", r.shortSummary)
        if (r.detailedSummary.isNotBlank() && r.detailedSummary != r.shortSummary) ResultCard("Detailed Summary", r.detailedSummary, accent = Nx.Purple)
        listOf(
          "Important Points" to r.keyPoints, "Action Items" to r.actionItems,
          "Important Dates" to r.dates, "Deadlines" to r.deadlines,
        ).forEach { (title, items) ->
          ResultCard(title, if (items.isEmpty()) "None found" else items.joinToString("\n") { "• $it" }, accent = Nx.Success)
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

// ------------------------------------------------------------------------------------------------
// Smart Reply
// ------------------------------------------------------------------------------------------------
@Composable
fun SmartReplyScreen(vm: MailAiViewModel, nav: NavActions) {
  val ctx = LocalContext.current
  val model = rememberActiveModel(vm)
  val op by vm.reply.collectAsStateWithLifecycle()
  val clipboard = LocalClipboardManager.current
  var email by rememberSaveable { mutableStateOf("") }
  var context by rememberSaveable { mutableStateOf("") }
  var intent by rememberSaveable { mutableStateOf("") }
  var lang by rememberSaveable { mutableStateOf<OutLang?>(null) }
  val effLang = lang ?: OutLang.AUTO
  // Editable copies of each suggestion.
  var edited by rememberSaveable { mutableStateOf(listOf<String>()) }
  var editing by rememberSaveable { mutableStateOf(-1) }
  LaunchedEffect(Unit) { vm.consumePrefill("reply")?.let { email = it.primary } }
  LaunchedEffect(op.result) { op.result?.let { edited = listOf(it.professional, it.friendly, it.short); editing = -1 } }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("Smart Reply", "Get smart reply suggestions", nav.back)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (model == null) NoModelBanner({ nav.go(Routes.MODELS) })
      NxField(email, { email = it }, "Paste the incoming email…", label = "Incoming email", minLines = 5, maxLines = 12)
      SoftButton("Paste from clipboard", { clipboard.getText()?.text?.let { email = it } }, Modifier.fillMaxWidth(), Icons.Filled.ContentPaste)
      NxField(context, { context = it }, "Earlier messages or background (optional)", label = "Conversation context", minLines = 2)
      NxField(intent, { intent = it }, "e.g. Say yes, but ask for one more day", label = "What do you want to say? (optional)", minLines = 2)
      SectionLabel("Reply language"); LangChips(effLang) { lang = it }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GradientButton("Generate Replies", { vm.generateReplies(model, email, context, intent, effLang) }, Modifier.weight(1f), icon = Icons.Filled.AutoAwesome, enabled = !op.running && email.isNotBlank())
      }
      if (op.result != null) SoftButton("Regenerate", { vm.generateReplies(model, email, context, intent, effLang) }, Modifier.fillMaxWidth(), Icons.Filled.Refresh, enabled = !op.running)
      RunStatus(op) { vm.cancel("reply", model) }
      if (op.result != null && edited.size == 3) {
        val titles = listOf("Professional", "Friendly", "Short")
        titles.forEachIndexed { i, t ->
          if (edited[i].isNotBlank()) {
            if (editing == i) {
              GlassCard(Modifier.fillMaxWidth()) {
                Text("Editing $t reply", color = Nx.Cyan, fontSize = 13.sp)
                NxField(edited[i], { v -> edited = edited.toMutableList().also { it[i] = v } }, "", minLines = 3, maxLines = 12)
                SoftButton("Done", { editing = -1 }, Modifier.padding(top = 8.dp).fillMaxWidth(), Icons.Filled.Check)
              }
            } else {
              ResultCard("$t Reply", edited[i], extra = {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                  SoftButton("Edit", { editing = i }, Modifier.weight(1f), Icons.Filled.Edit)
                  SoftButton("Save", { vm.saveDraft(EmailDraft(subject = "Re:", body = edited[i])) }, Modifier.weight(1f), Icons.Filled.Save)
                }
              })
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          GradientButton("Copy All", {
            copyToClipboard(ctx, titles.indices.filter { edited[it].isNotBlank() }.joinToString("\n\n") { "${titles[it]} Reply:\n${edited[it]}" })
          }, Modifier.weight(1f), icon = Icons.Filled.ContentCopy)
        }
        Text("MailAI never sends email. Copy or share a reply and send it from your mail app.", color = LocalNx.current.textDim, fontSize = 12.sp)
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

// ------------------------------------------------------------------------------------------------
// Rewrite Studio
// ------------------------------------------------------------------------------------------------
@Composable
fun RewriteScreen(vm: MailAiViewModel, nav: NavActions) {
  val ctx = LocalContext.current
  val model = rememberActiveModel(vm)
  val op by vm.rewrite.collectAsStateWithLifecycle()
  val clipboard = LocalClipboardManager.current
  var text by rememberSaveable { mutableStateOf("") }
  var mode by rememberSaveable { mutableStateOf(RewriteMode.PROFESSIONAL) }
  var lang by rememberSaveable { mutableStateOf<OutLang?>(null) }
  val effLang = lang ?: OutLang.AUTO
  LaunchedEffect(Unit) { vm.consumePrefill("rewrite")?.let { text = it.primary } }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("Rewrite Studio", "Improve your writing with AI", nav.back)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (model == null) NoModelBanner({ nav.go(Routes.MODELS) })
      NxField(text, { text = it }, "please send the mail as soon as possible. thanks", label = "Original text", minLines = 4, maxLines = 12)
      Text("${text.length} characters", color = LocalNx.current.textDim, fontSize = 12.sp)
      SoftButton("Paste from clipboard", { clipboard.getText()?.text?.let { text = it } }, Modifier.fillMaxWidth(), Icons.Filled.ContentPaste)
      SectionLabel("Rewrite style")
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RewriteMode.entries.forEach { NxChip(it.label, it == mode, { mode = it }) }
      }
      SectionLabel("Output language"); LangChips(effLang) { lang = it }
      GradientButton("Rewrite", { vm.rewriteText(model, text, mode, effLang) }, Modifier.fillMaxWidth().padding(top = 6.dp), icon = Icons.Filled.AutoAwesome, enabled = !op.running && text.isNotBlank())
      RunStatus(op) { vm.cancel("rewrite", model) }
      op.result?.let { r ->
        ResultCard("Improved Version · ${r.length} characters", r)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          SoftButton("Regenerate", { vm.rewriteText(model, text, mode, effLang) }, Modifier.weight(1f), Icons.Filled.Refresh, enabled = !op.running)
          SoftButton("Replace", { text = r; vm.resetOp("rewrite") }, Modifier.weight(1f), Icons.Filled.SwapHoriz)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          SoftButton("Copy", { copyToClipboard(ctx, r) }, Modifier.weight(1f), Icons.Filled.ContentCopy)
          SoftButton("Share", { shareText(ctx, r) }, Modifier.weight(1f), Icons.Filled.Share)
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

// ------------------------------------------------------------------------------------------------
// Translation
// ------------------------------------------------------------------------------------------------
@Composable
fun TranslateScreen(vm: MailAiViewModel, nav: NavActions) {
  val ctx = LocalContext.current
  val model = rememberActiveModel(vm)
  val op by vm.translation.collectAsStateWithLifecycle()
  val clipboard = LocalClipboardManager.current
  var text by rememberSaveable { mutableStateOf("") }
  var from by rememberSaveable { mutableStateOf("English") }
  var to by rememberSaveable { mutableStateOf("Bengali") }
  val fromAuto = from == "Auto"
  LaunchedEffect(Unit) { vm.consumePrefill("translate")?.let { text = it.primary } }
  val liveWarning =
    model?.let { m -> ModelLanguages.warning(m.name, to) ?: if (!fromAuto) ModelLanguages.warning(m.name, from) else null }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("Translation", "English ⇄ বাংলা and more", nav.back)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (model == null) NoModelBanner({ nav.go(Routes.MODELS) })
      SectionLabel("From")
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NxChip("Auto", fromAuto, { from = "Auto" })
        ModelLanguages.all.forEach { NxChip(it, it == from, { from = it }) }
      }
      SoftButton("Swap languages", { if (!fromAuto) { val t = from; from = to; to = t } }, Modifier.fillMaxWidth(), Icons.Filled.SwapHoriz, enabled = !fromAuto)
      SectionLabel("To")
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ModelLanguages.all.forEach { NxChip(it, it == to, { to = it }) }
      }
      liveWarning?.let { Banner(it) }
      NxField(text, { text = it }, "Text to translate", label = "Original text", minLines = 5, maxLines = 12)
      SoftButton("Paste from clipboard", { clipboard.getText()?.text?.let { text = it } }, Modifier.fillMaxWidth(), Icons.Filled.ContentPaste)
      GradientButton("Translate", { vm.translate(model, text, if (fromAuto) null else from, to) }, Modifier.fillMaxWidth().padding(top = 6.dp), icon = Icons.Filled.AutoAwesome, enabled = !op.running && text.isNotBlank())
      RunStatus(op) { vm.cancel("translation", model) }
      op.result?.let { r ->
        ResultCard("Translation ($to)", r)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          SoftButton("Copy", { copyToClipboard(ctx, r) }, Modifier.weight(1f), Icons.Filled.ContentCopy)
          SoftButton("Share", { shareText(ctx, r) }, Modifier.weight(1f), Icons.Filled.Share)
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}
