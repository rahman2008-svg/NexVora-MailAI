package com.nexvora.mailai.ui.screens

import android.os.StatFs
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.ai.edge.gallery.common.getModelStorageDir
import com.google.ai.edge.gallery.data.DownloadAuthError
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.ModelDownloadStatusType
import com.nexvora.mailai.ai.MailAiTask
import com.nexvora.mailai.ai.ModelLanguages
import com.nexvora.mailai.ui.MailAiViewModel
import com.nexvora.mailai.ui.components.Banner
import com.nexvora.mailai.ui.components.GlassCard
import com.nexvora.mailai.ui.components.GradientButton
import com.nexvora.mailai.ui.components.NxField
import com.nexvora.mailai.ui.components.SoftButton
import com.nexvora.mailai.ui.components.ToolTopBar
import com.nexvora.mailai.ui.components.formatBytes
import com.nexvora.mailai.ui.nav.LocalModelManager
import com.nexvora.mailai.ui.nav.NavActions
import com.nexvora.mailai.ui.theme.LocalNx
import com.nexvora.mailai.ui.theme.Nx

private fun freeBytes(context: android.content.Context): Long =
  try {
    StatFs(getModelStorageDir(context).also { it.mkdirs() }.absolutePath).availableBytes
  } catch (e: Exception) {
    0L
  }

@Composable
fun ModelCenterScreen(vm: MailAiViewModel, nav: NavActions) {
  val ctx = LocalContext.current
  val c = LocalNx.current
  val mm = LocalModelManager.current
  val ui by mm.uiState.collectAsStateWithLifecycle()
  val settings by vm.settings.collectAsStateWithLifecycle()
  val models = vm.mailModels(ui)
  var confirmDownload by remember { mutableStateOf<Model?>(null) }
  var confirmDelete by remember { mutableStateOf<Model?>(null) }
  var token by remember { mutableStateOf("") }
  var tokenSaved by remember { mutableStateOf(false) }
  val free = freeBytes(ctx)

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("AI Model Center", "Download once, use offline", nav.back)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      GlassCard(Modifier.fillMaxWidth()) {
        Text("Free storage: ${formatBytes(free)}", color = c.text, fontWeight = FontWeight.SemiBold)
        Text(
          "Models are real LiteRT-LM files downloaded from Hugging Face (litert-community and Google repositories). " +
            "Nothing downloads until you tap Download. After installing, all AI features work without internet.",
          color = c.textDim, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp),
        )
      }
      if (ui.loadingModelAllowlist && models.isEmpty()) Banner("Loading model list…")
      ui.loadingModelAllowlistError.takeIf { it.isNotBlank() && models.isEmpty() }?.let { Banner("Could not read the model list: $it", error = true) }

      models.forEach { model ->
        val status = ui.modelDownloadStatus[model.name]
        val type = status?.status ?: ModelDownloadStatusType.NOT_DOWNLOADED
        val installed = type == ModelDownloadStatusType.SUCCEEDED
        val active = installed && settings.activeModel == model.name
        val total = model.downloadInfo.totalBytes
        GlassCard(Modifier.fillMaxWidth()) {
          Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(model.displayName.ifBlank { model.name }, color = c.text, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            if (active) Text("ACTIVE", color = Nx.Success, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            else if (installed) Text("INSTALLED", color = Nx.Cyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }
          Text(
            "Size ${formatBytes(total)}" + (model.minDeviceMemoryInGb?.let { " · needs about $it GB RAM" } ?: ""),
            color = c.textDim, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp),
          )
          ModelLanguages.supported(model.name)?.let {
            Text(
              when {
                it.size == 1 -> "Documented language: English only"
                "Bengali" in it -> "Documented: ${it.size} languages incl. Bengali"
                else -> "Documented: ${it.size} languages (Bengali not listed)"
              },
              color = c.textDim, fontSize = 12.sp,
            )
          }
          if (model.info.isNotBlank()) Text(model.info.take(160), color = c.textDim, fontSize = 12.sp, maxLines = 3, modifier = Modifier.padding(top = 4.dp))
          if (mm.isModelMemoryLow(model)) Banner("This device may not have enough memory for this model.", modifier = Modifier.padding(top = 8.dp))

          when (type) {
            ModelDownloadStatusType.IN_PROGRESS, ModelDownloadStatusType.UNZIPPING -> {
              val got = status?.receivedBytes ?: 0L
              val denom = (status?.totalBytes?.takeIf { it > 0 } ?: total).coerceAtLeast(1)
              LinearProgressIndicator(progress = { (got.toFloat() / denom).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), color = Nx.Cyan)
              Text(
                (if (type == ModelDownloadStatusType.UNZIPPING) "Unpacking… " else "") + "${formatBytes(got)} of ${formatBytes(denom)} (${(got * 100 / denom)}%)",
                color = c.text, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp),
              )
              SoftButton("Cancel download", { mm.cancelDownloadModel(model) }, Modifier.padding(top = 8.dp).fillMaxWidth(), Icons.Filled.Stop)
            }
            ModelDownloadStatusType.SUCCEEDED -> {
              Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (active) SoftButton("In use", {}, Modifier.weight(1f), Icons.Filled.CheckCircle, enabled = false)
                else GradientButton("Use this model", { vm.activate(model, ui) }, Modifier.weight(1f))
                SoftButton("Delete", { confirmDelete = model }, Modifier.weight(1f), Icons.Filled.Delete, danger = true)
              }
            }
            else -> {
              status?.errorMessage?.takeIf { it.isNotBlank() && type == ModelDownloadStatusType.FAILED }?.let {
                Banner("Download failed: ${it.take(140)}", error = true, modifier = Modifier.padding(top = 8.dp))
              }
              status?.authError?.let {
                Banner(
                  if (it == DownloadAuthError.NEEDS_SIGN_IN) "This model is gated on Hugging Face. Paste a Hugging Face access token below (read access), then download again."
                  else "Your Hugging Face account must accept this model's license on its Hugging Face page first, then download again.",
                  modifier = Modifier.padding(top = 8.dp),
                )
              }
              GradientButton(
                if (type == ModelDownloadStatusType.PARTIALLY_DOWNLOADED) "Resume download" else "Download · ${formatBytes(total)}",
                { confirmDownload = model }, Modifier.padding(top = 10.dp).fillMaxWidth(), icon = Icons.Filled.Download,
              )
            }
          }
        }
      }

      GlassCard(Modifier.fillMaxWidth()) {
        Text("Hugging Face access token (only for gated models)", color = c.text, fontWeight = FontWeight.SemiBold)
        Text(
          "Some Gemma models require accepting a license on huggingface.co. Create a read-only token in your Hugging Face account and paste it here. " +
            "It is stored on this device and used only to download models.",
          color = c.textDim, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp),
        )
        NxField(token, { token = it; tokenSaved = false }, "hf_…", label = "Access token")
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          SoftButton("Save token", {
            if (token.isNotBlank()) {
              mm.saveAccessToken(token.trim(), "", System.currentTimeMillis() + 365L * 24 * 3600 * 1000)
              token = ""; tokenSaved = true
            }
          }, Modifier.weight(1f), enabled = token.isNotBlank())
          SoftButton("Remove saved", { mm.clearAccessToken(); tokenSaved = false }, Modifier.weight(1f), danger = true)
        }
        if (tokenSaved) Text("Token saved on this device.", color = Nx.Success, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
      }
      Spacer(Modifier.height(24.dp))
    }
  }

  confirmDownload?.let { m ->
    val need = m.downloadInfo.totalBytes
    val enough = free > need + need / 10
    AlertDialog(
      onDismissRequest = { confirmDownload = null },
      title = { Text("Download ${m.displayName.ifBlank { m.name }}?") },
      text = {
        Text(
          "Download size: ${formatBytes(need)}\nFree storage: ${formatBytes(free)}\n\n" +
            if (enough) "Large files are best downloaded on Wi-Fi. You can cancel at any time."
            else "Not enough free storage. Free up space or choose a smaller model."
        )
      },
      confirmButton = {
        TextButton(enabled = enough, onClick = {
          val task = mm.getTaskById(MailAiTask.TASK_ID)
          mm.downloadModel(task = task, model = m)
          confirmDownload = null
        }) { Text("Download") }
      },
      dismissButton = { TextButton({ confirmDownload = null }) { Text("Cancel") } },
    )
  }
  confirmDelete?.let { m ->
    AlertDialog(
      onDismissRequest = { confirmDelete = null },
      title = { Text("Delete ${m.displayName.ifBlank { m.name }}?") },
      text = { Text("The model file (${formatBytes(m.downloadInfo.totalBytes)}) is removed from this device. You can download it again later.") },
      confirmButton = { TextButton({ mm.deleteModel(m); if (settings.activeModel == m.name) vm.clearActiveModel(); confirmDelete = null }) { Text("Delete", color = Nx.Error) } },
      dismissButton = { TextButton({ confirmDelete = null }) { Text("Cancel") } },
    )
  }
}
