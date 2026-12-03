package com.nexvora.mailai.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "email_drafts")
data class EmailDraft(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val recipient: String = "",
  val subject: String = "",
  val body: String = "",
  val tone: String = "PROFESSIONAL",
  val language: String = "AUTO",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

/** One AI result: a generated draft, summary, set of replies, rewrite or translation. */
@Entity(tableName = "email_history", indices = [Index("type"), Index("createdAt")])
data class EmailHistory(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  /** [com.nexvora.mailai.domain.HistoryType] name. */
  val type: String,
  val title: String,
  val input: String,
  val output: String,
  val modelName: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_templates")
data class SavedTemplate(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val category: String,
  val title: String,
  val subject: String,
  val body: String,
  val createdAt: Long = System.currentTimeMillis(),
)

/** Small key/value table for app state that benefits from transactional persistence. */
@Entity(tableName = "user_preferences")
data class UserPreference(@PrimaryKey val key: String, val value: String)
