package com.nexvora.mailai.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

/**
 * Local-only database. The schema is exported to app/schemas for review.
 *
 * Migration strategy: every schema change bumps [VERSION] and appends an explicit [Migration] to
 * [MIGRATIONS]. Destructive migration is intentionally NOT enabled: user drafts must never be
 * silently wiped by an app update.
 */
@Database(
  entities = [EmailDraft::class, EmailHistory::class, SavedTemplate::class, UserPreference::class],
  version = MailDatabase.VERSION,
  exportSchema = true,
)
abstract class MailDatabase : RoomDatabase() {
  abstract fun draftDao(): EmailDraftDao

  abstract fun historyDao(): EmailHistoryDao

  abstract fun templateDao(): SavedTemplateDao

  abstract fun preferenceDao(): UserPreferenceDao

  companion object {
    const val VERSION = 1
    const val NAME = "nexvora_mailai.db"

    /** Empty for v1; future schema versions append their migrations here. */
    val MIGRATIONS: Array<Migration> = arrayOf()
  }
}
