package com.nexvora.mailai.ai

import com.nexvora.mailai.domain.OutLang
import com.nexvora.mailai.domain.RewriteMode
import com.nexvora.mailai.domain.SummaryLength
import com.nexvora.mailai.domain.Tone

/**
 * Builds the specialized prompt for each task. All prompts: define the task, apply language and
 * tone, forbid invented facts, forbid chatter, and request a rigid output format that the
 * services can parse.
 */
object EmailPromptBuilder {
  private const val COMMON_RULES =
    "Rules: Use only facts given by the user. Never invent names, dates, numbers, promises or " +
      "details. If something is missing, use a short placeholder in square brackets such as " +
      "[Your Name]. Preserve every important fact. Do not add explanations, notes or comments " +
      "about your work. Do not use markdown."

  private fun languageLine(lang: OutLang, autoHint: String): String =
    lang.promptName?.let { "Write the output in $it." } ?: autoHint

  fun draft(
    recipient: String,
    subjectHint: String,
    purpose: String,
    details: String,
    tone: Tone,
    lang: OutLang,
  ): String =
    buildString {
      appendLine("You are NexVora MailAI, an email writing assistant. Write ONE complete, ready-to-send email.")
      appendLine("Tone: ${tone.instruction}.")
      appendLine(languageLine(lang, "Write the email in the same language as the user's request below."))
      appendLine(COMMON_RULES)
      appendLine()
      if (recipient.isNotBlank()) appendLine("Recipient: ${recipient.trim()}")
      if (subjectHint.isNotBlank()) appendLine("Subject idea: ${subjectHint.trim()}")
      appendLine("Purpose: ${purpose.trim()}")
      if (details.isNotBlank()) appendLine("Details / instructions: ${details.trim()}")
      appendLine()
      appendLine("Output EXACTLY in this format and nothing else:")
      appendLine("SUBJECT: <one line subject>")
      appendLine("BODY:")
      appendLine("<greeting, body paragraphs, closing>")
    }

  fun summarize(email: String, length: SummaryLength, lang: OutLang): String {
    val size =
      when (length) {
        SummaryLength.SHORT -> "Keep every section very brief: DETAILED SUMMARY at most 2 sentences, at most 3 bullets per list."
        SummaryLength.MEDIUM -> "DETAILED SUMMARY 3 to 5 sentences, at most 5 bullets per list."
        SummaryLength.DETAILED -> "DETAILED SUMMARY a thorough paragraph of 6 to 9 sentences, up to 8 bullets per list."
      }
    return buildString {
      appendLine("You are NexVora MailAI, an email analysis assistant. Analyze the email below.")
      appendLine(languageLine(lang, "Write the analysis in the same language as the email."))
      appendLine("$COMMON_RULES If a section has nothing, write exactly: None")
      appendLine(size)
      appendLine()
      appendLine("EMAIL:")
      appendLine(email.trim())
      appendLine("END OF EMAIL")
      appendLine()
      appendLine("Output EXACTLY these section headers, each on its own line, in this order:")
      appendLine("SHORT SUMMARY:")
      appendLine("DETAILED SUMMARY:")
      appendLine("KEY POINTS:")
      appendLine("ACTION ITEMS:")
      appendLine("IMPORTANT DATES:")
      appendLine("DEADLINES:")
      appendLine("Use '- ' bullets for the last four sections.")
    }
  }

  fun replies(email: String, context: String, intent: String, lang: OutLang): String =
    buildString {
      appendLine("You are NexVora MailAI, an email reply assistant. Write THREE different replies to the incoming email.")
      appendLine(languageLine(lang, "Write each reply in the same language as the incoming email."))
      appendLine(COMMON_RULES)
      appendLine("Each reply must answer what the sender asked and must not promise anything the user did not say.")
      appendLine()
      appendLine("INCOMING EMAIL:")
      appendLine(email.trim())
      appendLine("END OF INCOMING EMAIL")
      if (context.isNotBlank()) {
        appendLine()
        appendLine("CONVERSATION CONTEXT: ${context.trim()}")
      }
      if (intent.isNotBlank()) {
        appendLine()
        appendLine("WHAT THE USER WANTS TO SAY: ${intent.trim()}")
      }
      appendLine()
      appendLine("Output EXACTLY in this format and nothing else:")
      appendLine("PROFESSIONAL REPLY:")
      appendLine("<a complete, polished, professional reply>")
      appendLine("FRIENDLY REPLY:")
      appendLine("<a complete, warm, friendly reply>")
      appendLine("SHORT REPLY:")
      appendLine("<one or two sentences>")
    }

  fun rewrite(text: String, mode: RewriteMode, lang: OutLang): String =
    buildString {
      appendLine("You are NexVora MailAI, a writing assistant.")
      appendLine(mode.instruction)
      appendLine(languageLine(lang, "Keep the same language as the original text."))
      appendLine(COMMON_RULES)
      appendLine("Output ONLY the rewritten text.")
      appendLine()
      appendLine("TEXT:")
      appendLine(text.trim())
    }

  fun translate(text: String, from: String?, to: String): String =
    buildString {
      appendLine("You are NexVora MailAI, a translator.")
      appendLine(
        if (from == null) "Translate the text below into $to."
        else "Translate the text below from $from into $to."
      )
      appendLine("Keep the meaning, tone, names, numbers, dates and line breaks. Do not add or remove information.")
      appendLine("Output ONLY the translation, with no notes.")
      appendLine()
      appendLine("TEXT:")
      appendLine(text.trim())
    }

  /** Turns a template into a drafting purpose so templates work with AI drafting. */
  fun templatePurpose(category: String, title: String, body: String): String =
    "Write an email based on this template ($category - $title). Keep its structure and fill it " +
      "naturally. Template:\n$body"
}
