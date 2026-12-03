package com.nexvora.mailai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.ai.edge.gallery.ui.common.MobileDataDownloadConfirmationHost
import com.nexvora.mailai.ui.components.BrandFooter
import com.nexvora.mailai.ui.components.NxBackground
import com.nexvora.mailai.ui.nav.LocalModelManager
import com.nexvora.mailai.ui.nav.NavActions
import com.nexvora.mailai.ui.nav.Routes
import com.nexvora.mailai.ui.screens.AboutScreen
import com.nexvora.mailai.ui.screens.DraftScreen
import com.nexvora.mailai.ui.screens.EditorScreen
import com.nexvora.mailai.ui.screens.HistoryDetailScreen
import com.nexvora.mailai.ui.screens.HistoryScreen
import com.nexvora.mailai.ui.screens.HomeScreen
import com.nexvora.mailai.ui.screens.LegalScreen
import com.nexvora.mailai.ui.screens.ModelCenterScreen
import com.nexvora.mailai.ui.screens.OnboardingScreen
import com.nexvora.mailai.ui.screens.PrivacyScreen
import com.nexvora.mailai.ui.screens.RewriteScreen
import com.nexvora.mailai.ui.screens.SettingsScreen
import com.nexvora.mailai.ui.screens.SmartReplyScreen
import com.nexvora.mailai.ui.screens.SplashScreen
import com.nexvora.mailai.ui.screens.SummarizerScreen
import com.nexvora.mailai.ui.screens.TemplatesScreen
import com.nexvora.mailai.ui.screens.ToolsScreen
import com.nexvora.mailai.ui.screens.TranslateScreen
import com.nexvora.mailai.ui.theme.LocalNx
import com.nexvora.mailai.ui.theme.MailAiTheme
import com.nexvora.mailai.ui.theme.Nx
import com.nexvora.mailai.util.SharedTextBus

private data class Tab(val route: String, val label: String, val icon: ImageVector, val group: Set<String>)

private val tabs =
  listOf(
    Tab(Routes.HOME, "Home", Icons.Filled.Home, setOf(Routes.HOME)),
    Tab(Routes.TOOLS, "Tools", Icons.Filled.Build, Routes.toolRoutes),
    Tab(Routes.HISTORY, "History", Icons.Filled.History, Routes.historyRoutes),
    Tab(Routes.SETTINGS, "Settings", Icons.Filled.Settings, Routes.settingsRoutes),
  )

@Composable
fun MailApp() {
  val vm: MailAiViewModel = hiltViewModel()
  val mm = LocalModelManager.current
  remember(mm) { vm.bind(mm); true }
  val settings by vm.settings.collectAsStateWithLifecycle()
  val sharedText by SharedTextBus.pending.collectAsStateWithLifecycle()

  MailAiTheme(settings.theme) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val actions =
      remember(nav) {
        NavActions(
          go = { r -> nav.navigate(r) { launchSingleTop = true } },
          back = { if (!nav.popBackStack()) nav.navigate(Routes.HOME) },
        )
      }
    val c = LocalNx.current

    NxBackground {
      Column {
        Column(Modifier.weight(1f).imePadding()) {
          MailNavHost(nav, vm, actions, settings.onboardingDone)
        }
        if (route != null && route !in Routes.noBottomBar) {
          Column(Modifier.background(c.surface).navigationBarsPadding()) {
            NavigationBar(containerColor = c.surface, windowInsets = androidx.compose.foundation.layout.WindowInsets(0)) {
              tabs.forEach { t ->
                val selected = route in t.group
                NavigationBarItem(
                  selected = selected,
                  onClick = {
                    nav.navigate(t.route) {
                      popUpTo(Routes.HOME) { saveState = false }
                      launchSingleTop = true
                    }
                  },
                  icon = { Icon(t.icon, t.label) },
                  label = { Text(t.label) },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Nx.Cyan, selectedTextColor = Nx.Cyan,
                    indicatorColor = Nx.Purple.copy(alpha = 0.25f),
                    unselectedIconColor = c.textDim, unselectedTextColor = c.textDim,
                  ),
                )
              }
            }
            BrandFooter()
          }
        }
      }
    }

    // Offers shared text to a tool. Only shown once the user is past splash/onboarding.
    val text = sharedText
    if (text != null && route != null && route !in Routes.noBottomBar) {
      AlertDialog(
        onDismissRequest = { SharedTextBus.consume() },
        title = { Text("Text received") },
        text = { Text("What would you like to do with the shared text?\n\n“${text.take(120)}${if (text.length > 120) "…" else ""}”") },
        confirmButton = {
          Column {
            listOf("Summarize" to ("summarize" to Routes.SUMMARIZE), "Smart Reply" to ("reply" to Routes.REPLY),
              "Rewrite" to ("rewrite" to Routes.REWRITE), "Translate" to ("translate" to Routes.TRANSLATE)).forEach { (label, p) ->
              TextButton({ vm.setPrefill(Prefill(p.first, text)); SharedTextBus.consume(); actions.go(p.second) }) { Text(label) }
            }
          }
        },
        dismissButton = { TextButton({ SharedTextBus.consume() }) { Text("Cancel") } },
      )
    }
    MobileDataDownloadConfirmationHost(mm)
  }
}

@Composable
private fun MailNavHost(nav: NavHostController, vm: MailAiViewModel, a: NavActions, onboardingDone: Boolean) {
  NavHost(nav, startDestination = Routes.SPLASH) {
    composable(Routes.SPLASH) {
      SplashScreen {
        val next = if (vm.settings.value.onboardingDone) Routes.HOME else Routes.ONBOARDING
        nav.navigate(next) { popUpTo(Routes.SPLASH) { inclusive = true } }
      }
    }
    composable(Routes.ONBOARDING) {
      OnboardingScreen {
        vm.finishOnboarding()
        nav.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
      }
    }
    composable(Routes.HOME) { HomeScreen(vm, a) }
    composable(Routes.TOOLS) { ToolsScreen(a) }
    composable(Routes.HISTORY) { HistoryScreen(vm, a) }
    composable(Routes.SETTINGS) { SettingsScreen(vm, a) }
    composable(Routes.DRAFT) { DraftScreen(vm, a) }
    composable(Routes.EDITOR, arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
      EditorScreen(vm, a, e.arguments?.getLong("id") ?: 0L)
    }
    composable(Routes.SUMMARIZE) { SummarizerScreen(vm, a) }
    composable(Routes.REPLY) { SmartReplyScreen(vm, a) }
    composable(Routes.REWRITE) { RewriteScreen(vm, a) }
    composable(Routes.TEMPLATES) { TemplatesScreen(vm, a) }
    composable(Routes.TRANSLATE) { TranslateScreen(vm, a) }
    composable(Routes.MODELS) { ModelCenterScreen(vm, a) }
    composable(Routes.ABOUT) { AboutScreen(a) }
    composable(Routes.PRIVACY) { PrivacyScreen(a) }
    composable(Routes.LEGAL) { LegalScreen(a) }
    composable(Routes.HISTORY_DETAIL, arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
      HistoryDetailScreen(vm, a, e.arguments?.getLong("id") ?: 0L)
    }
  }
}
