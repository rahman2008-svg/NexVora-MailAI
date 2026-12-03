package com.nexvora.mailai.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nexvora.mailai.domain.OutLang
import com.nexvora.mailai.domain.Tone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mailDataStore by preferencesDataStore(name = "nexvora_mailai_prefs")

data class MailSettings(
  val onboardingDone: Boolean = false,
  /** DARK (default), LIGHT or SYSTEM. */
  val theme: String = "DARK",
  val defaultTone: Tone = Tone.PROFESSIONAL,
  val defaultOutLang: OutLang = OutLang.AUTO,
  val activeModel: String = "",
  val userName: String = "",
)

/** DataStore-backed application preferences. */
class MailPreferences(private val context: Context) {
  private object K {
    val onboarding = booleanPreferencesKey("onboarding_done")
    val theme = stringPreferencesKey("theme")
    val tone = stringPreferencesKey("default_tone")
    val lang = stringPreferencesKey("default_out_lang")
    val model = stringPreferencesKey("active_model")
    val name = stringPreferencesKey("user_name")
  }

  val settings: Flow<MailSettings> = context.mailDataStore.data.map { it.toSettings() }

  private fun Preferences.toSettings() =
    MailSettings(
      onboardingDone = this[K.onboarding] ?: false,
      theme = this[K.theme] ?: "DARK",
      defaultTone = Tone.from(this[K.tone]),
      defaultOutLang = OutLang.from(this[K.lang]),
      activeModel = this[K.model] ?: "",
      userName = this[K.name] ?: "",
    )

  suspend fun setOnboardingDone() {
    context.mailDataStore.edit { it[K.onboarding] = true }
  }

  suspend fun setTheme(v: String) {
    context.mailDataStore.edit { it[K.theme] = v }
  }

  suspend fun setTone(v: Tone) {
    context.mailDataStore.edit { it[K.tone] = v.name }
  }

  suspend fun setOutLang(v: OutLang) {
    context.mailDataStore.edit { it[K.lang] = v.name }
  }

  suspend fun setActiveModel(v: String) {
    context.mailDataStore.edit { it[K.model] = v }
  }

  suspend fun setUserName(v: String) {
    context.mailDataStore.edit { it[K.name] = v.trim() }
  }
}
