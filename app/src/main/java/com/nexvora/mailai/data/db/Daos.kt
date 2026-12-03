package com.nexvora.mailai.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EmailDraftDao {
  @Query("SELECT * FROM email_drafts ORDER BY updatedAt DESC") fun observeAll(): Flow<List<EmailDraft>>

  @Query("SELECT * FROM email_drafts ORDER BY updatedAt DESC LIMIT :limit")
  fun observeRecent(limit: Int): Flow<List<EmailDraft>>

  @Query("SELECT * FROM email_drafts WHERE id = :id") suspend fun get(id: Long): EmailDraft?

  @Insert suspend fun insert(draft: EmailDraft): Long

  @Update suspend fun update(draft: EmailDraft)

  @Delete suspend fun delete(draft: EmailDraft)

  @Query("DELETE FROM email_drafts WHERE id = :id") suspend fun deleteById(id: Long)

  @Query("DELETE FROM email_drafts") suspend fun deleteAll()
}

@Dao
interface EmailHistoryDao {
  @Query("SELECT * FROM email_history ORDER BY createdAt DESC") fun observeAll(): Flow<List<EmailHistory>>

  @Query("SELECT * FROM email_history ORDER BY createdAt DESC LIMIT :limit")
  fun observeRecent(limit: Int): Flow<List<EmailHistory>>

  @Query("SELECT * FROM email_history WHERE id = :id") suspend fun get(id: Long): EmailHistory?

  @Insert suspend fun insert(item: EmailHistory): Long

  @Query("DELETE FROM email_history WHERE id = :id") suspend fun deleteById(id: Long)

  @Query("DELETE FROM email_history") suspend fun deleteAll()
}

@Dao
interface SavedTemplateDao {
  @Query("SELECT * FROM saved_templates ORDER BY createdAt DESC") fun observeAll(): Flow<List<SavedTemplate>>

  @Insert suspend fun insert(t: SavedTemplate): Long

  @Update suspend fun update(t: SavedTemplate)

  @Query("DELETE FROM saved_templates WHERE id = :id") suspend fun deleteById(id: Long)

  @Query("DELETE FROM saved_templates") suspend fun deleteAll()
}

@Dao
interface UserPreferenceDao {
  @Query("SELECT value FROM user_preferences WHERE `key` = :key") suspend fun get(key: String): String?

  @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(pref: UserPreference)

  @Query("DELETE FROM user_preferences") suspend fun deleteAll()
}
