@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.nexvora.mailai.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.ai.edge.gallery.common.getModelStorageDir
import com.nexvora.mailai.domain.OutLang
import com.nexvora.mailai.domain.Tone
import com.nexvora.mailai.ui.MailAiViewModel
import com.nexvora.mailai.ui.components.BrandFooter
import com.nexvora.mailai.ui.components.GlassCard
import com.nexvora.mailai.ui.components.NxChip
import com.nexvora.mailai.ui.components.NxField
import com.nexvora.mailai.ui.components.SectionLabel
import com.nexvora.mailai.ui.components.SoftButton
import com.nexvora.mailai.ui.components.ToolTopBar
import com.nexvora.mailai.ui.components.formatBytes
import com.nexvora.mailai.ui.nav.NavActions
import com.nexvora.mailai.ui.nav.Routes
import com.nexvora.mailai.ui.theme.LocalNx
import com.nexvora.mailai.ui.theme.Nx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val APP_VERSION = "1.0.0"

@Composable
private fun NavRow(title: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
  val c = LocalNx.current
  GlassCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = onClick) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(icon, null, tint = Nx.Cyan)
      Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
        Text(title, color = c.text, fontWeight = FontWeight.SemiBold)
        Text(sub, color = c.textDim, fontSize = 12.sp)
      }
      Icon(Icons.Filled.ChevronRight, null, tint = c.textDim)
    }
  }
}

private fun dirSize(f: java.io.File): Long =
  if (!f.exists()) 0L else if (f.isFile) f.length() else f.listFiles()?.sumOf { dirSize(it) } ?: 0L

@Composable
fun SettingsScreen(vm: MailAiViewModel, nav: NavActions) {
  val ctx = LocalContext.current
  val c = LocalNx.current
  val s by vm.settings.collectAsStateWithLifecycle()
  var name by remember(s.userName) { mutableStateOf(s.userName) }
  var modelBytes by remember { mutableStateOf(0L) }
  var confirmHistory by remember { mutableStateOf(false) }
  var confirmAll by remember { mutableStateOf(false) }
  val history by vm.repo.history().collectAsStateWithLifecycle(emptyList())
  val drafts by vm.repo.drafts().collectAsStateWithLifecycle(emptyList())
  LaunchedEffect(Unit) { modelBytes = withContext(Dispatchers.IO) { dirSize(getModelStorageDir(ctx)) } }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("Settings", "NexVora MailAI $APP_VERSION")
    Column(Modifier.padding(horizontal = 16.dp)) {
      SectionLabel("Your name (used in the greeting)")
      NxField(name, { name = it; vm.setUserName(it) }, "Optional")
      SectionLabel("Theme")
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("DARK" to "Dark", "LIGHT" to "Light", "SYSTEM" to "System").forEach { (k, l) -> NxChip(l, s.theme == k, { vm.setTheme(k) }) }
      }
      SectionLabel("Default writing tone")
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Tone.entries.forEach { NxChip(it.label, s.defaultTone == it, { vm.setTone(it) }) }
      }
      SectionLabel("Default output language")
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutLang.entries.forEach { NxChip(it.label, s.defaultOutLang == it, { vm.setOutLang(it) }) }
      }
      Spacer(Modifier.height(8.dp))
      NavRow("AI model management", "Download, switch and delete models", Icons.Filled.AutoAwesome) { nav.go(Routes.MODELS) }

      SectionLabel("Storage")
      GlassCard(Modifier.fillMaxWidth()) {
        Text("AI models on device: ${formatBytes(modelBytes)}", color = c.text)
        Text("${history.size} saved results · ${drafts.size} saved drafts", color = c.textDim, fontSize = 13.sp)
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          SoftButton("Clear history", { confirmHistory = true }, Modifier.weight(1f), Icons.Filled.Storage, danger = true)
          SoftButton("Delete all data", { confirmAll = true }, Modifier.weight(1f), Icons.Filled.DeleteForever, danger = true)
        }
        Text("Models are removed separately in Model Center.", color = c.textDim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
      }

      SectionLabel("About")
      NavRow("Privacy", "How your email stays on your device", Icons.Filled.Lock) { nav.go(Routes.PRIVACY) }
      NavRow("About NexVora MailAI", "Developer, publisher and version", Icons.Filled.Info) { nav.go(Routes.ABOUT) }
      NavRow("Legal notices", "Open source licenses and attribution", Icons.Filled.Gavel) { nav.go(Routes.LEGAL) }
      Text("App version $APP_VERSION", color = c.textDim, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
      Spacer(Modifier.height(16.dp))
    }
  }
  if (confirmHistory) {
    AlertDialog(
      onDismissRequest = { confirmHistory = false },
      title = { Text("Clear history?") },
      text = { Text("All generated results will be deleted from this device. Saved drafts are kept.") },
      confirmButton = { TextButton({ vm.clearHistory(); confirmHistory = false }) { Text("Clear", color = Nx.Error) } },
      dismissButton = { TextButton({ confirmHistory = false }) { Text("Cancel") } },
    )
  }
  if (confirmAll) {
    AlertDialog(
      onDismissRequest = { confirmAll = false },
      title = { Text("Delete all data?") },
      text = { Text("Drafts, history, saved templates and stored values are permanently deleted from this device. Downloaded AI models are not affected.") },
      confirmButton = { TextButton({ vm.wipeAllData(); confirmAll = false }) { Text("Delete everything", color = Nx.Error) } },
      dismissButton = { TextButton({ confirmAll = false }) { Text("Cancel") } },
    )
  }
}

@Composable
fun AboutScreen(nav: NavActions) {
  val c = LocalNx.current
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("About", null, nav.back)
    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      NexLogo(96.dp)
      Row(Modifier.padding(top = 8.dp)) {
        Text("NexVora ", color = c.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("MailAI", color = Nx.Cyan, fontSize = 28.sp, fontWeight = FontWeight.Bold)
      }
      Text("Smart Email Assistant", color = c.textDim)
      Text("Write Smarter. Reply Better. Save Time.", color = Nx.Cyan, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
      Spacer(Modifier.height(16.dp))
      GlassCard(Modifier.fillMaxWidth()) {
        Info("Version", APP_VERSION)
        Info("Developed by", "Prince AR Abdur Rahman")
        Info("Published by", "NexVora Lab's Ofc")
        Info("Mission", "Building innovative, privacy-friendly digital products for everyone.")
        Info("Copyright", "© 2026 NexVora Lab's Ofc.")
      }
      Spacer(Modifier.height(16.dp))
      Text("🚀 NexVora Lab's Ofc — Building The Future! 💜", color = c.text, textAlign = TextAlign.Center, fontSize = 13.sp)
      Text(
        "Built on the open-source Google AI Edge Gallery (Apache License 2.0). See Legal notices.",
        color = c.textDim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp),
      )
    }
  }
}

@Composable
private fun Info(label: String, value: String) {
  val c = LocalNx.current
  Column(Modifier.padding(vertical = 5.dp)) {
    Text(label, color = c.textDim, fontSize = 12.sp)
    Text(value, color = c.text, fontSize = 15.sp)
  }
}

@Composable
fun PrivacyScreen(nav: NavActions) {
  val c = LocalNx.current
  val points =
    listOf(
      "On-device AI" to "Drafting, summarizing, replying, rewriting and translating run on your phone using a model stored on your phone. Email text is never sent to a server.",
      "Works offline" to "After a model is downloaded, no internet connection is needed for any AI feature.",
      "What uses the network" to "Only the optional model download (from Hugging Face) and, if you choose, the model list is read from the app itself. No analytics, ads, accounts or crash reporting are included.",
      "Local storage" to "Drafts, history and templates are stored in a private database on this device. Delete any item, clear history, or delete all data in Settings.",
      "No logging" to "Your email contents are not written to logs.",
      "You stay in control" to "MailAI never sends an email. You copy or share a result and send it yourself from your mail app.",
      "Gmail" to "Gmail integration is not part of version 1.0.0. If it is added later it will require your explicit sign-in and consent.",
      "Permissions" to "The app asks for internet access (model download) and notifications (download progress). It does not request contacts, storage, camera or microphone.",
    )
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("Privacy", "Your email stays yours", nav.back)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      points.forEach { (t, b) ->
        GlassCard(Modifier.fillMaxWidth()) {
          Text(t, color = Nx.Cyan, fontWeight = FontWeight.SemiBold)
          Text(b, color = c.text, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

@Composable
fun LegalScreen(nav: NavActions) {
  val ctx = LocalContext.current
  val c = LocalNx.current
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("Legal notices", null, nav.back)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      GlassCard(Modifier.fillMaxWidth()) {
        Text("Google AI Edge Gallery", color = Nx.Cyan, fontWeight = FontWeight.SemiBold)
        Text(
          "NexVora MailAI reuses model-management and on-device inference code from the Google AI Edge Gallery project, " +
            "Copyright 2025 Google LLC, licensed under the Apache License, Version 2.0 (http://www.apache.org/licenses/LICENSE-2.0). " +
            "The code has been modified. The full license text ships with the source as LICENSE and NOTICE.",
          color = c.text, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp),
        )
      }
      GlassCard(Modifier.fillMaxWidth()) {
        Text("AI models", color = Nx.Cyan, fontWeight = FontWeight.SemiBold)
        Text(
          "Models you download are provided by their publishers under their own licenses (for example the Gemma Terms of Use and the Qwen license). " +
            "Review them on each model's Hugging Face page before use. Model output can be wrong: always review before sending.",
          color = c.text, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp),
        )
      }
      SoftButton("Open source libraries", {
        ctx.startActivity(Intent(ctx, com.google.android.gms.oss.licenses.OssLicensesMenuActivity::class.java))
      }, Modifier.fillMaxWidth(), Icons.Filled.Gavel)
      Text("© 2026 NexVora Lab's Ofc.", color = c.textDim, fontSize = 12.sp)
      Spacer(Modifier.height(24.dp))
    }
  }
}
