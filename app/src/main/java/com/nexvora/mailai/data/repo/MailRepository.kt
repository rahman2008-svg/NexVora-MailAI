package com.nexvora.mailai.data.repo

import com.nexvora.mailai.data.db.EmailDraft
import com.nexvora.mailai.data.db.EmailDraftDao
import com.nexvora.mailai.data.db.EmailHistory
import com.nexvora.mailai.data.db.EmailHistoryDao
import com.nexvora.mailai.data.db.SavedTemplate
import com.nexvora.mailai.data.db.SavedTemplateDao
import com.nexvora.mailai.data.db.UserPreference
import com.nexvora.mailai.data.db.UserPreferenceDao
import com.nexvora.mailai.domain.HistoryType
import kotlinx.coroutines.flow.Flow

/** Single access point to local storage. Nothing stored here ever leaves the device. */
class MailRepository(
  private val draftDao: EmailDraftDao,
  private val historyDao: EmailHistoryDao,
  private val templateDao: SavedTemplateDao,
  private val prefDao: UserPreferenceDao,
) {
  // Drafts
  fun drafts(): Flow<List<EmailDraft>> = draftDao.observeAll()

  fun recentDrafts(limit: Int = 3): Flow<List<EmailDraft>> = draftDao.observeRecent(limit)

  suspend fun draft(id: Long): EmailDraft? = draftDao.get(id)

  /** Inserts when [EmailDraft.id] is 0, otherwise updates. Returns the row id. */
  suspend fun saveDraft(d: EmailDraft): Long =
    if (d.id == 0L) {
      draftDao.insert(d)
    } else {
      draftDao.update(d.copy(updatedAt = System.currentTimeMillis()))
      d.id
    }

  suspend fun deleteDraft(id: Long) = draftDao.deleteById(id)

  // History
  fun history(): Flow<List<EmailHistory>> = historyDao.observeAll()

  fun recentHistory(limit: Int = 4): Flow<List<EmailHistory>> = historyDao.observeRecent(limit)

  suspend fun historyItem(id: Long): EmailHistory? = historyDao.get(id)

  suspend fun addHistory(
    type: HistoryType,
    title: String,
    input: String,
    output: String,
    model: String,
  ): Long =
    historyDao.insert(
      EmailHistory(
        type = type.name,
        title = title.take(80),
        input = input,
        output = output,
        modelName = model,
      )
    )

  suspend fun deleteHistory(id: Long) = historyDao.deleteById(id)

  suspend fun clearHistory() = historyDao.deleteAll()

  // Templates
  fun savedTemplates(): Flow<List<SavedTemplate>> = templateDao.observeAll()

  suspend fun saveTemplate(t: SavedTemplate): Long =
    if (t.id == 0L) {
      templateDao.insert(t)
    } else {
      templateDao.update(t)
      t.id
    }

  suspend fun deleteTemplate(id: Long) = templateDao.deleteById(id)

  // Misc key/value
  suspend fun pref(key: String): String? = prefDao.get(key)

  suspend fun setPref(key: String, value: String) = prefDao.put(UserPreference(key, value))

  /** Deletes drafts, history, saved templates and stored key/values. */
  suspend fun wipeAll() {
    draftDao.deleteAll()
    historyDao.deleteAll()
    templateDao.deleteAll()
    prefDao.deleteAll()
  }
}
