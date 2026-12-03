package com.nexvora.mailai.ai

import android.content.Context
import com.google.ai.edge.gallery.data.ConfigKeys
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.ModelDownloadStatusType
import com.google.ai.edge.gallery.runtime.EXTRA_CONTEXT_MAX_OUTPUT_TOKENS
import com.google.ai.edge.gallery.runtime.runtimeHelper
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** A failure that is safe and useful to show to the user as-is. */
class AiException(val userMessage: String, cause: Throwable? = null) : Exception(userMessage, cause)

/** Text that was shortened to fit the model's context window. */
data class FittedInput(val text: String, val truncated: Boolean)

/**
 * Real on-device inference. Every call goes through the LiteRT-LM runtime that ships with the
 * reused Google AI Edge Gallery infrastructure ([runtimeHelper]); nothing here fakes output.
 *
 * Each request uses an EPHEMERAL conversation (fresh context, no history leakage between emails)
 * and requests are serialized with a mutex because one engine instance serves one request at a
 * time. Email text is never logged.
 */
class AiEngine(private val context: Context, private val modelManager: ModelManagerViewModel) {
  private val lock = Mutex()

  fun isDownloaded(model: Model): Boolean =
    modelManager.getModelDownloadStatus(model).status == ModelDownloadStatusType.SUCCEEDED

  /** Context window (prompt + reply) the model was configured with. */
  fun contextTokens(model: Model): Int =
    model.getIntConfigValue(key = ConfigKeys.MAX_TOKENS, defaultValue = 2048).coerceAtLeast(512)

  /** Reply budget: at most [wanted], never more than half the context window. */
  fun outputBudget(model: Model, wanted: Int): Int = wanted.coerceAtMost(contextTokens(model) / 2)

  /**
   * Shortens [text] so that prompt overhead + [text] + reply fit the context window. Characters per
   * token is estimated conservatively (non-Latin scripts such as Bengali cost far more tokens).
   */
  fun fit(model: Model, text: String, wantedOutput: Int, overheadTokens: Int = 350): FittedInput {
    val nonAscii = text.count { it.code > 127 }
    val ratio = if (text.isEmpty()) 0.0 else nonAscii.toDouble() / text.length
    val charsPerToken = if (ratio > 0.3) 1.2 else 3.2
    val inputTokens = contextTokens(model) - outputBudget(model, wantedOutput) - overheadTokens
    val maxChars = (inputTokens.coerceAtLeast(120) * charsPerToken).toInt()
    return if (text.length <= maxChars) FittedInput(text, false)
    else FittedInput(text.take(maxChars).trimEnd(), true)
  }

  /** Loads the model into memory if needed. Returns normally when ready, throws [AiException]. */
  suspend fun ensureLoaded(model: Model) {
    if (!isDownloaded(model)) {
      throw AiException("${model.displayName.ifBlank { model.name }} is not downloaded. Open Model Center to download it.")
    }
    if (model.instance != null) return
    val task =
      modelManager.getTaskById(MailAiTask.TASK_ID)
        ?: throw AiException("The AI task is not ready yet. Please try again in a moment.")
    var error: String? = null
    modelManager.initializeModel(
      context = context,
      task = task,
      model = model,
      onDone = {},
      onError = { error = it },
    )
    val state =
      withTimeoutOrNull(LOAD_TIMEOUT_MS) {
        model.initStatusFlow.first {
          it is Model.InitializationStatus.Initialized || it is Model.InitializationStatus.Failed
        }
      }
    when {
      state is Model.InitializationStatus.Initialized && model.instance != null -> return
      state == null -> throw AiException("Loading the model took too long. Close other apps and try again, or pick a smaller model.")
      else -> throw AiException(friendly(error ?: (state as? Model.InitializationStatus.Failed)?.error?.message))
    }
  }

  /**
   * Runs [prompt] on [model] and returns the full reply. [onPartial] receives the text generated so
   * far (streaming). Cancelling the calling coroutine stops native generation.
   */
  suspend fun generate(
    model: Model,
    prompt: String,
    wantedOutputTokens: Int,
    onPartial: (String) -> Unit = {},
  ): String {
    if (prompt.isBlank()) throw AiException("Please enter some text first.")
    return lock.withLock {
      ensureLoaded(model)
      val builder = StringBuilder()
      val scope = CoroutineScope(currentCoroutineContext())
      val failure: String? =
        try {
          suspendCancellableCoroutine { cont ->
            val finished = AtomicBoolean(false)
            fun finish(err: String?) {
              if (finished.compareAndSet(false, true) && cont.isActive) cont.resume(err)
            }
            cont.invokeOnCancellation { runCatching { model.runtimeHelper.stopResponse(model) } }
            try {
              model.runtimeHelper.runInference(
                model = model,
                input = prompt,
                resultListener = { partial, done, _ ->
                  if (partial.isNotEmpty()) {
                    builder.append(partial)
                    onPartial(builder.toString())
                  }
                  if (done) finish(null)
                },
                cleanUpListener = {},
                onError = { message -> finish(message) },
                coroutineScope = scope,
                extraContext =
                  mapOf(
                    EPHEMERAL_KEY to "true",
                    EXTRA_CONTEXT_MAX_OUTPUT_TOKENS to outputBudget(model, wantedOutputTokens).toString(),
                  ),
              )
            } catch (t: Throwable) {
              finish(t.message ?: "Unexpected error")
            }
          }
        } catch (c: CancellationException) {
          throw c
        }
      if (failure != null && builder.isBlank()) throw AiException(friendly(failure))
      val text = clean(builder.toString())
      if (text.isBlank()) {
        throw AiException("The model returned an empty response. Try again, shorten the input, or switch model.")
      }
      text
    }
  }

  /** Stops any generation in flight (used by explicit Stop buttons). */
  fun stop(model: Model) {
    runCatching { model.runtimeHelper.stopResponse(model) }
  }

  private fun clean(raw: String): String =
    raw.replace(Regex("<end_of_turn>|<start_of_turn>(model|user)?|<\\|im_end\\|>|<eos>"), "").trim()

  private fun friendly(raw: String?): String {
    val m = raw.orEmpty()
    return when {
      m.contains("out of memory", true) || m.contains("OOM", false) || m.contains("alloc", true) ->
        "Not enough memory to run this model. Close other apps or choose a smaller model in Model Center."
      m.contains("GPU", true) || m.contains("OpenCL", true) || m.contains("delegate", true) ->
        "GPU acceleration failed on this device. Try again; the app will fall back to CPU if available."
      m.contains("not initialized", true) || m.contains("No active conversation", true) ->
        "The model is not loaded. Open Model Center and activate a model."
      m.contains("compat", true) || m.contains("format", true) || m.contains("version", true) ->
        "This model file is not compatible with the runtime on your device. Delete it and try another model."
      m.isBlank() -> "The model failed to start. Please try again."
      else -> "AI error: ${m.take(160)}"
    }
  }

  companion object {
    /** Same key the runtime helper reads to start a one-shot conversation. */
    private const val EPHEMERAL_KEY = "aicore_ephemeral_inference"
    private const val LOAD_TIMEOUT_MS = 180_000L
  }
}
