package com.nexvora.mailai.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import com.nexvora.mailai.ui.MailAiViewModel

object Routes {
  const val SPLASH = "splash"
  const val ONBOARDING = "onboarding"
  const val HOME = "home"
  const val TOOLS = "tools"
  const val HISTORY = "history"
  const val SETTINGS = "settings"
  const val DRAFT = "draft"
  const val EDITOR = "editor/{id}"
  const val SUMMARIZE = "summarize"
  const val REPLY = "reply"
  const val REWRITE = "rewrite"
  const val TEMPLATES = "templates"
  const val TRANSLATE = "translate"
  const val MODELS = "models"
  const val ABOUT = "about"
  const val PRIVACY = "privacy"
  const val LEGAL = "legal"
  const val HISTORY_DETAIL = "history_item/{id}"

  fun editor(id: Long) = "editor/$id"
  fun historyItem(id: Long) = "history_item/$id"

  /** Routes that belong under the Tools tab for bottom-bar highlighting. */
  val toolRoutes = setOf(TOOLS, DRAFT, EDITOR, SUMMARIZE, REPLY, REWRITE, TEMPLATES, TRANSLATE)
  val settingsRoutes = setOf(SETTINGS, MODELS, ABOUT, PRIVACY, LEGAL)
  val historyRoutes = setOf(HISTORY, HISTORY_DETAIL)
  val noBottomBar = setOf(SPLASH, ONBOARDING)
}

/** Navigation callbacks handed to every screen. */
class NavActions(val go: (String) -> Unit, val back: () -> Unit)

/** The reused Gallery model manager (downloads, storage, engine), provided by MainActivity. */
val LocalModelManager = compositionLocalOf<ModelManagerViewModel> { error("ModelManagerViewModel not provided") }

/** The currently active, downloaded model, or null. Recomposes when downloads/settings change. */
@Composable
fun rememberActiveModel(vm: MailAiViewModel): Model? {
  val mm = LocalModelManager.current
  val ui by mm.uiState.collectAsStateWithLifecycle()
  val s by vm.settings.collectAsStateWithLifecycle()
  return vm.activeModel(ui, s)
}
