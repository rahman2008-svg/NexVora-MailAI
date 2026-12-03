package com.nexvora.mailai.ai

import com.google.ai.edge.gallery.data.Model
import com.nexvora.mailai.domain.OutLang
import com.nexvora.mailai.domain.RewriteMode
import com.nexvora.mailai.domain.SummaryLength
import com.nexvora.mailai.domain.Tone

/** Result wrapper that tells the UI when the input had to be shortened for the model. */
data class Generated<T>(val value: T, val inputTruncated: Boolean)

data class DraftResult(val subject: String, val body: String)

data class SummaryResult(
  val shortSummary: String,
  val detailedSummary: String,
  val keyPoints: List<String>,
  val actionItems: List<String>,
  val dates: List<String>,
  val deadlines: List<String>,
  val raw: String,
)

data class ReplyResult(val professional: String, val friendly: String, val short: String)

/** Parsing helpers shared by the services. */
internal object Parse {
  /** Splits [text] on lines that start with one of [headers] (case-insensitive, optional colon). */
  fun sections(text: String, headers: List<String>): Map<String, String> {
    val result = LinkedHashMap<String, StringBuilder>()
    var current: String? = null
    for (line in text.lines()) {
      val trimmed = line.trim().trimStart('*', '#', ' ').trimEnd('*', ' ')
      val hit =
        headers.firstOrNull { h ->
          trimmed.equals(h, true) || trimmed.equals("$h:", true) || trimmed.startsWith("$h:", true)
        }
      if (hit != null) {
        current = hit
        result.getOrPut(hit) { StringBuilder() }
        val rest = trimmed.substring(hit.length).trimStart(':', ' ')
        if (rest.isNotEmpty()) result[hit]!!.appendLine(rest)
      } else if (current != null) {
        result[current]!!.appendLine(line)
      }
    }
    return result.mapValues { it.value.toString().trim() }
  }

  fun bullets(block: String?): List<String> {
    if (block.isNullOrBlank()) return emptyList()
    val items =
      block.lines().map { it.trim().removePrefix("-").removePrefix("•").removePrefix("*").trim() }
        .filter { it.isNotEmpty() }
    return if (items.size == 1 && items[0].equals("none", true)) emptyList() else items
  }
}

class EmailDraftingService(private val engine: AiEngine) {
  suspend fun draft(
    model: Model,
    recipient: String,
    subjectHint: String,
    purpose: String,
    details: String,
    tone: Tone,
    lang: OutLang,
    onPartial: (String) -> Unit = {},
  ): Generated<DraftResult> {
    if (purpose.isBlank() && details.isBlank()) throw AiException("Describe what the email is about first.")
    val fitted = engine.fit(model, "$purpose\n$details", wantedOutput = 700)
    val prompt =
      EmailPromptBuilder.draft(
        recipient,
        subjectHint,
        if (fitted.truncated) fitted.text else purpose,
        if (fitted.truncated) "" else details,
        tone,
        lang,
      )
    val raw = engine.generate(model, prompt, wantedOutputTokens = 700, onPartial = onPartial)
    return Generated(parse(raw, subjectHint), fitted.truncated)
  }

  internal fun parse(raw: String, subjectHint: String): DraftResult {
    val bodyIdx = Regex("(?im)^\\s*BODY\\s*:").find(raw)
    val subjIdx = Regex("(?im)^\\s*SUBJECT\\s*:\\s*(.*)$").find(raw)
    val subject = subjIdx?.groupValues?.get(1)?.trim().orEmpty().ifBlank { subjectHint.trim() }
    val body =
      if (bodyIdx != null) raw.substring(bodyIdx.range.last + 1).trim()
      else raw.replace(Regex("(?im)^\\s*SUBJECT\\s*:.*$"), "").trim()
    return DraftResult(subject, body)
  }
}

class SummarizationService(private val engine: AiEngine) {
  suspend fun summarize(
    model: Model,
    email: String,
    length: SummaryLength,
    lang: OutLang,
    onPartial: (String) -> Unit = {},
  ): Generated<SummaryResult> {
    val wantedOut = if (length == SummaryLength.DETAILED) 900 else 600
    val fitted = engine.fit(model, email, wantedOutput = wantedOut)
    val raw =
      engine.generate(
        model,
        EmailPromptBuilder.summarize(fitted.text, length, lang),
        wantedOut,
        onPartial,
      )
    val s =
      Parse.sections(
        raw,
        listOf("SHORT SUMMARY", "DETAILED SUMMARY", "KEY POINTS", "ACTION ITEMS", "IMPORTANT DATES", "DEADLINES"),
      )
    val result =
      SummaryResult(
        shortSummary = s["SHORT SUMMARY"].orEmpty(),
        detailedSummary = s["DETAILED SUMMARY"].orEmpty(),
        keyPoints = Parse.bullets(s["KEY POINTS"]),
        actionItems = Parse.bullets(s["ACTION ITEMS"]),
        dates = Parse.bullets(s["IMPORTANT DATES"]),
        deadlines = Parse.bullets(s["DEADLINES"]),
        raw = raw,
      )
    // If the model ignored the format entirely, keep its text as the summary rather than nothing.
    val usable =
      if (result.shortSummary.isBlank() && result.detailedSummary.isBlank())
        result.copy(detailedSummary = raw, shortSummary = raw.take(240))
      else result
    return Generated(usable, fitted.truncated)
  }
}

class SmartReplyService(private val engine: AiEngine) {
  suspend fun replies(
    model: Model,
    email: String,
    context: String,
    intent: String,
    lang: OutLang,
    onPartial: (String) -> Unit = {},
  ): Generated<ReplyResult> {
    val fitted = engine.fit(model, email + context + intent, wantedOutput = 800)
    val emailText = if (fitted.truncated) fitted.text else email
    val raw =
      engine.generate(
        model,
        EmailPromptBuilder.replies(emailText, if (fitted.truncated) "" else context, if (fitted.truncated) "" else intent, lang),
        800,
        onPartial,
      )
    val s = Parse.sections(raw, listOf("PROFESSIONAL REPLY", "FRIENDLY REPLY", "SHORT REPLY"))
    val pro = s["PROFESSIONAL REPLY"].orEmpty()
    val fr = s["FRIENDLY REPLY"].orEmpty()
    val sh = s["SHORT REPLY"].orEmpty()
    if (pro.isBlank() && fr.isBlank() && sh.isBlank()) {
      throw AiException("The model did not return three replies. Try Regenerate, or switch to a larger model.")
    }
    return Generated(ReplyResult(pro, fr, sh), fitted.truncated)
  }
}

class RewriteService(private val engine: AiEngine) {
  suspend fun rewrite(
    model: Model,
    text: String,
    mode: RewriteMode,
    lang: OutLang,
    onPartial: (String) -> Unit = {},
  ): Generated<String> {
    val fitted = engine.fit(model, text, wantedOutput = 800)
    val out = engine.generate(model, EmailPromptBuilder.rewrite(fitted.text, mode, lang), 800, onPartial)
    return Generated(out, fitted.truncated)
  }
}

class TranslationService(private val engine: AiEngine) {
  suspend fun translate(
    model: Model,
    text: String,
    from: String?,
    to: String,
    onPartial: (String) -> Unit = {},
  ): Generated<String> {
    val fitted = engine.fit(model, text, wantedOutput = 900)
    val out = engine.generate(model, EmailPromptBuilder.translate(fitted.text, from, to), 900, onPartial)
    return Generated(out, fitted.truncated)
  }
}

/**
 * Language support as DOCUMENTED by each model's publisher (not measured on-device). Used only to
 * warn the user; the model is never blocked from trying.
 */
object ModelLanguages {
  val all =
    listOf(
      "English", "Bengali", "Hindi", "Urdu", "Arabic", "Spanish", "French", "German", "Portuguese",
      "Italian", "Russian", "Chinese", "Japanese", "Korean", "Turkish", "Indonesian",
    )

  private val gemmaMulti = all.toSet()
  private val qwen =
    setOf("English", "Chinese", "French", "Spanish", "Portuguese", "German", "Italian", "Russian", "Japanese", "Korean", "Arabic", "Indonesian", "Turkish")

  /** Languages the model documentation lists, or null when unknown. */
  fun supported(modelName: String): Set<String>? =
    when {
      modelName.startsWith("Gemma3-1B") -> setOf("English")
      modelName.startsWith("Gemma-3n") || modelName.startsWith("Gemma-4") -> gemmaMulti
      modelName.startsWith("Qwen2.5") -> qwen
      else -> null
    }

  /** A user-facing warning when [language] is not documented as supported, else null. */
  fun warning(modelName: String, language: String): String? {
    val s = supported(modelName) ?: return "Language support for this model is not documented. Results may vary."
    return if (language in s) null
    else "$modelName is not documented to support $language. Output may be poor; try Gemma-3n or Gemma-4 for $language."
  }
}
