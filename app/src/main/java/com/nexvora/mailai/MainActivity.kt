package com.nexvora.mailai

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import com.nexvora.mailai.ui.MailApp
import com.nexvora.mailai.ui.nav.LocalModelManager
import com.nexvora.mailai.util.SharedTextBus
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
  private val modelManagerViewModel: ModelManagerViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    if (savedInstanceState == null) handleShare(intent)
    // Reads the model list bundled in assets/model_allowlist.json (no network needed).
    modelManagerViewModel.loadModelAllowlist()
    setContent {
      CompositionLocalProvider(LocalModelManager provides modelManagerViewModel) { MailApp() }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleShare(intent)
  }

  override fun onResume() {
    super.onResume()
    modelManagerViewModel.setAppInForeground(true)
  }

  override fun onPause() {
    super.onPause()
    modelManagerViewModel.setAppInForeground(false)
  }

  /** "Share to MailAI": plain text shared from another app is offered to the Summarizer. */
  private fun handleShare(intent: Intent?) {
    if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
      intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }?.let { SharedTextBus.post(it) }
    }
  }
}
