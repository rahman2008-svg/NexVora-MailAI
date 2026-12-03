package com.nexvora.mailai.domain

enum class Tone(val label: String, val instruction: String) {
  PROFESSIONAL("Professional", "professional, clear and respectful"),
  FORMAL("Formal", "formal and courteous, suitable for official correspondence"),
  FRIENDLY("Friendly", "warm, friendly and approachable"),
  POLITE("Polite", "very polite and considerate"),
  CASUAL("Casual", "relaxed and casual, but still respectful"),
  PERSUASIVE("Persuasive", "persuasive and confident, with a clear call to action");

  companion object {
    fun from(name: String?): Tone = entries.firstOrNull { it.name == name } ?: PROFESSIONAL
  }
}

enum class OutLang(val label: String, val promptName: String?) {
  ENGLISH("English", "English"),
  BENGALI("বাংলা", "Bengali (Bangla, written in Bengali script)"),
  AUTO("Auto Detect", null);

  companion object {
    fun from(name: String?): OutLang = entries.firstOrNull { it.name == name } ?: AUTO
  }
}

enum class HistoryType(val label: String) {
  DRAFT("Drafts"),
  SUMMARY("Summaries"),
  REPLY("Replies"),
  REWRITE("Rewrites"),
  TRANSLATION("Translations"),
}

enum class RewriteMode(val label: String, val instruction: String) {
  PROFESSIONAL("Make Professional", "Rewrite the text so it sounds professional."),
  POLITE("Make Polite", "Rewrite the text so it sounds polite and considerate."),
  FRIENDLY("Make Friendly", "Rewrite the text so it sounds warm and friendly."),
  FORMAL("Make Formal", "Rewrite the text in a formal register."),
  CONCISE("Make Concise", "Rewrite the text to be shorter and more direct while keeping every important fact."),
  GRAMMAR("Improve Grammar", "Fix grammar, spelling and punctuation only. Keep the wording and tone as close to the original as possible."),
  SIMPLE("Simplify Language", "Rewrite the text using simple, easy-to-understand words and short sentences."),
  EXPAND("Expand Text", "Expand the text with a little more detail and courtesy, without inventing new facts."),
}

enum class SummaryLength(val label: String) { SHORT("Short"), MEDIUM("Medium"), DETAILED("Detailed") }

/** A built-in email template (editable, usable with AI drafting). */
data class EmailTemplate(
  val id: String,
  val category: String,
  val title: String,
  val subject: String,
  val body: String,
)
