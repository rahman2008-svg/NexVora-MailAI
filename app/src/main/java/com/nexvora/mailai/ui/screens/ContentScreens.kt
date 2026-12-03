@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.nexvora.mailai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexvora.mailai.ai.EmailPromptBuilder
import com.nexvora.mailai.data.db.EmailDraft
import com.nexvora.mailai.data.db.EmailHistory
import com.nexvora.mailai.data.db.SavedTemplate
import com.nexvora.mailai.domain.EmailTemplate
import com.nexvora.mailai.domain.HistoryType
import com.nexvora.mailai.domain.OutLang
import com.nexvora.mailai.domain.RewriteMode
import com.nexvora.mailai.domain.Templates
import com.nexvora.mailai.domain.Tone
import com.nexvora.mailai.ui.MailAiViewModel
import com.nexvora.mailai.ui.Prefill
import com.nexvora.mailai.ui.components.Banner
import com.nexvora.mailai.ui.components.GlassCard
import com.nexvora.mailai.ui.components.GradientButton
import com.nexvora.mailai.ui.components.NoModelBanner
import com.nexvora.mailai.ui.components.NxChip
import com.nexvora.mailai.ui.components.NxField
import com.nexvora.mailai.ui.components.ResultCard
import com.nexvora.mailai.ui.components.SoftButton
import com.nexvora.mailai.ui.components.ToolTopBar
import com.nexvora.mailai.ui.components.copyToClipboard
import com.nexvora.mailai.ui.components.shareText
import com.nexvora.mailai.ui.components.wordCount
import com.nexvora.mailai.ui.nav.NavActions
import com.nexvora.mailai.ui.nav.Routes
import com.nexvora.mailai.ui.nav.rememberActiveModel
import com.nexvora.mailai.ui.theme.LocalNx
import com.nexvora.mailai.ui.theme.Nx
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay

// ------------------------------------------------------------------------------------------------
// Draft Editor (id 0 = new blank draft). Autosaves locally ~1s after the last edit.
// ------------------------------------------------------------------------------------------------
@Composable
fun EditorScreen(vm: MailAiViewModel, nav: NavActions, draftId: Long) {
  val ctx = LocalContext.current
  val model = rememberActiveModel(vm)
  val settings by vm.settings.collectAsStateWithLifecycle()
  val draftOp by vm.draft.collectAsStateWithLifecycle()
  val rewriteOp by vm.rewrite.collectAsStateWithLifecycle()
  var id by rememberSaveable { mutableLongStateOf(draftId) }
  var loaded by rememberSaveable { mutableStateOf(draftId == 0L) }
  var recipient by rememberSaveable { mutableStateOf("") }
  var subject by rememberSaveable { mutableStateOf("") }
  var body by rememberSaveable { mutableStateOf("") }
  var tone by rememberSaveable { mutableStateOf("") }
  var lang by rememberSaveable { mutableStateOf("") }
  var status by rememberSaveable { mutableStateOf("") }
  var awaitingDraft by remember { mutableStateOf(false) }
  var awaitingRewrite by remember { mutableStateOf(false) }
  var menu by remember { mutableStateOf(false) }
  var confirmDelete by remember { mutableStateOf(false) }

  LaunchedEffect(draftId) {
    if (draftId != 0L && !loaded) {
      vm.loadDraft(draftId)?.let { recipient = it.recipient; subject = it.subject; body = it.body; tone = it.tone; lang = it.language }
      loaded = true
    }
  }
  // Autosave: debounce on edits, insert once then update.
  LaunchedEffect(subject, body, recipient, loaded) {
    if (!loaded || (subject.isBlank() && body.isBlank())) return@LaunchedEffect
    delay(1000)
    vm.saveDraft(EmailDraft(id = id, recipient = recipient, subject = subject, body = body,
      tone = tone.ifBlank { settings.defaultTone.name }, language = lang.ifBlank { settings.defaultOutLang.name })) { saved ->
      id = saved; status = "Saved"
    }
  }
  LaunchedEffect(draftOp.result) {
    if (awaitingDraft) draftOp.result?.let { r ->
      if (r.subject.isNotBlank()) subject = r.subject
      body = r.body; awaitingDraft = false; vm.resetOp("draft")
    }
  }
  LaunchedEffect(rewriteOp.result) {
    if (awaitingRewrite) rewriteOp.result?.let { body = it; awaitingRewrite = false; vm.resetOp("rewrite") }
  }
  val busy = draftOp.running || rewriteOp.running
  val err = draftOp.error ?: rewriteOp.error

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("Draft Editor", if (status.isNotEmpty()) "$status on this device" else "Edit and refine", nav.back) {
      IconButton(onClick = { vm.saveDraft(EmailDraft(id = id, recipient = recipient, subject = subject, body = body,
        tone = tone.ifBlank { settings.defaultTone.name }, language = lang.ifBlank { settings.defaultOutLang.name })) { id = it; status = "Saved" } }) {
        Icon(Icons.Filled.Save, "Save", tint = Nx.Purple)
      }
      if (id != 0L) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "Delete", tint = LocalNx.current.textDim) }
    }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (model == null) NoModelBanner({ nav.go(Routes.MODELS) })
      NxField(recipient, { recipient = it }, "example@email.com", label = "To (optional)")
      NxField(subject, { subject = it }, "Subject", label = "Subject")
      NxField(body, { body = it }, "Write your email…", label = "Email body", minLines = 10, maxLines = 30)
      Text("${wordCount(body)} words · ${body.length} characters", color = LocalNx.current.textDim, fontSize = 12.sp)
      err?.let { Banner(it, error = true) }
      if (busy) {
        Banner("Working on-device…")
        SoftButton("Stop", { vm.cancel("draft", model); vm.cancel("rewrite", model); awaitingDraft = false; awaitingRewrite = false }, Modifier.fillMaxWidth())
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SoftButton("Copy", { copyToClipboard(ctx, if (subject.isBlank()) body else "Subject: $subject\n\n$body") }, Modifier.weight(1f), Icons.Filled.ContentCopy)
        SoftButton("Share", { shareText(ctx, body, subject.ifBlank { null }) }, Modifier.weight(1f), Icons.Filled.Share)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SoftButton("Regenerate", {
          awaitingDraft = true
          vm.generateDraft(model, recipient, "", subject.ifBlank { "Write an email" },
            if (body.isBlank()) "" else "Improve and rewrite this existing draft, keeping its facts:\n$body",
            Tone.from(tone.ifBlank { settings.defaultTone.name }), OutLang.from(lang.ifBlank { settings.defaultOutLang.name }))
        }, Modifier.weight(1f), Icons.Filled.Refresh, enabled = !busy && (subject.isNotBlank() || body.isNotBlank()))
        Row(Modifier.weight(1f)) {
          SoftButton("Rewrite", { menu = true }, Modifier.fillMaxWidth(), Icons.Filled.AutoAwesome, enabled = !busy && body.isNotBlank())
          DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            RewriteMode.entries.forEach { m ->
              DropdownMenuItem(text = { Text(m.label) }, onClick = {
                menu = false; awaitingRewrite = true
                vm.rewriteText(model, body, m, OutLang.from(lang.ifBlank { settings.defaultOutLang.name }))
              })
            }
          }
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
  if (confirmDelete) {
    AlertDialog(
      onDismissRequest = { confirmDelete = false },
      title = { Text("Delete this draft?") },
      text = { Text("It will be removed from this device.") },
      confirmButton = { TextButton({ vm.deleteDraft(id); confirmDelete = false; nav.back() }) { Text("Delete", color = Nx.Error) } },
      dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } },
    )
  }
}

// ------------------------------------------------------------------------------------------------
// Templates
// ------------------------------------------------------------------------------------------------
@Composable
fun TemplatesScreen(vm: MailAiViewModel, nav: NavActions) {
  val c = LocalNx.current
  val saved by vm.repo.savedTemplates().collectAsStateWithLifecycle(emptyList())
  var category by rememberSaveable { mutableStateOf("All") }
  var open by remember { mutableStateOf<EmailTemplate?>(null) }
  var openSavedId by remember { mutableStateOf(0L) }

  val all = Templates.all + saved.map { EmailTemplate("saved_${it.id}", it.category, it.title, it.subject, it.body) }
  val shown = if (category == "All") all else all.filter { it.category == category }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("Email Templates", "Edit a template, then use it with AI", nav.back)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NxChip("All", category == "All", { category = "All" })
        Templates.categories.forEach { NxChip(it, it == category, { category = it }) }
      }
      shown.forEach { t ->
        GlassCard(Modifier.fillMaxWidth(), onClick = {
          open = t; openSavedId = if (t.id.startsWith("saved_")) t.id.removePrefix("saved_").toLong() else 0L
        }) {
          Text(t.category, color = Nx.Cyan, fontSize = 12.sp)
          Text(t.title, color = c.text, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
          Text(t.body, color = c.textDim, fontSize = 13.sp, maxLines = 2)
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }

  open?.let { t ->
    var subject by remember(t) { mutableStateOf(t.subject) }
    var body by remember(t) { mutableStateOf(t.body) }
    AlertDialog(
      onDismissRequest = { open = null },
      title = { Text("${t.category}: ${t.title}") },
      text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          NxField(subject, { subject = it }, "Subject", label = "Subject")
          NxField(body, { body = it }, "Body", label = "Body", minLines = 8, maxLines = 16)
          Text("Replace [placeholders] yourself, or let AI fill them in.", fontSize = 12.sp, color = c.textDim)
        }
      },
      confirmButton = {
        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
          TextButton({
            vm.setPrefill(Prefill("draft", EmailPromptBuilder.templatePurpose(t.category, t.title, body), subject)); open = null; nav.go(Routes.DRAFT)
          }) { Text("Use with AI Drafting") }
          TextButton({
            vm.saveDraft(EmailDraft(subject = subject, body = body)) { nav.go(Routes.editor(it)) }; open = null
          }) { Text("Open in Editor") }
          TextButton({
            vm.saveTemplate(SavedTemplate(id = openSavedId, category = t.category, title = if (openSavedId == 0L) "${t.title} (mine)" else t.title, subject = subject, body = body)); open = null
          }) { Text(if (openSavedId == 0L) "Save as my template" else "Update my template") }
        }
      },
      dismissButton = {
        Row {
          if (openSavedId != 0L) TextButton({ vm.deleteTemplate(openSavedId); open = null }) { Text("Delete", color = Nx.Error) }
          TextButton({ open = null }) { Text("Close") }
        }
      },
    )
  }
}

// ------------------------------------------------------------------------------------------------
// History
// ------------------------------------------------------------------------------------------------
private data class Row_(val key: String, val route: String, val type: String, val title: String, val preview: String, val time: Long, val deleteId: Long, val isDraft: Boolean)

@Composable
fun HistoryScreen(vm: MailAiViewModel, nav: NavActions) {
  val c = LocalNx.current
  val history by vm.repo.history().collectAsStateWithLifecycle(emptyList())
  val drafts by vm.repo.drafts().collectAsStateWithLifecycle(emptyList())
  var query by rememberSaveable { mutableStateOf("") }
  var tab by rememberSaveable { mutableStateOf("ALL") }
  var confirmAll by remember { mutableStateOf(false) }
  val df = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

  val rows =
    (history.map { Row_("h${it.id}", Routes.historyItem(it.id), it.type, it.title, it.output, it.createdAt, it.id, false) } +
      drafts.map { Row_("d${it.id}", Routes.editor(it.id), HistoryType.DRAFT.name, it.subject.ifBlank { "(No subject)" }, it.body, it.updatedAt, it.id, true) })
      .filter { tab == "ALL" || it.type == tab }
      .filter { query.isBlank() || it.title.contains(query, true) || it.preview.contains(query, true) }
      .sortedByDescending { it.time }

  Column(Modifier.fillMaxSize()) {
    ToolTopBar("History", "Stored only on this device") {
      IconButton(onClick = { confirmAll = true }) { Icon(Icons.Filled.DeleteSweep, "Delete all", tint = Nx.Error) }
    }
    Column(Modifier.padding(horizontal = 16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      NxField(query, { query = it }, "Search history", leading = Icons.Filled.Search)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NxChip("All", tab == "ALL", { tab = "ALL" })
        HistoryType.entries.forEach { NxChip(it.label, tab == it.name, { tab = it.name }) }
      }
      if (rows.isEmpty()) Text("Nothing here yet.", color = c.textDim, modifier = Modifier.padding(24.dp))
      rows.forEach { r ->
        GlassCard(Modifier.fillMaxWidth(), onClick = { nav.go(r.route) }) {
          Row {
            Column(Modifier.weight(1f)) {
              Text(HistoryType.valueOf(r.type).label.removeSuffix("s") + if (r.isDraft) " · saved" else "", color = Nx.Cyan, fontSize = 12.sp)
              Text(r.title.ifBlank { "Untitled" }, color = c.text, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1)
              Text(r.preview, color = c.textDim, fontSize = 13.sp, maxLines = 2)
              Text(df.format(Date(r.time)), color = c.textDim, fontSize = 11.sp)
            }
            IconButton(onClick = { if (r.isDraft) vm.deleteDraft(r.deleteId) else vm.deleteHistory(r.deleteId) }) {
              Icon(Icons.Filled.Delete, "Delete", tint = c.textDim)
            }
          }
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
  if (confirmAll) {
    AlertDialog(
      onDismissRequest = { confirmAll = false },
      title = { Text("Delete all history?") },
      text = { Text("All generated results and saved drafts will be permanently removed from this device.") },
      confirmButton = { TextButton({ vm.clearHistory(); drafts.forEach { vm.deleteDraft(it.id) }; confirmAll = false }) { Text("Delete all", color = Nx.Error) } },
      dismissButton = { TextButton({ confirmAll = false }) { Text("Cancel") } },
    )
  }
}

@Composable
fun HistoryDetailScreen(vm: MailAiViewModel, nav: NavActions, itemId: Long) {
  val ctx = LocalContext.current
  var item by remember { mutableStateOf<EmailHistory?>(null) }
  var missing by remember { mutableStateOf(false) }
  LaunchedEffect(itemId) { item = vm.repo.historyItem(itemId); missing = item == null }
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar(item?.let { HistoryType.valueOf(it.type).label.removeSuffix("s") } ?: "Item", item?.modelName?.ifBlank { null }, nav.back)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      if (missing) Banner("This item no longer exists.")
      item?.let { h ->
        if (h.input.isNotBlank()) ResultCard("Original input", h.input, accent = Nx.Purple)
        ResultCard("Result", h.output)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          SoftButton("Copy", { copyToClipboard(ctx, h.output) }, Modifier.weight(1f), Icons.Filled.ContentCopy)
          SoftButton("Share", { shareText(ctx, h.output) }, Modifier.weight(1f), Icons.Filled.Share)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          SoftButton("Edit", {
            when (HistoryType.valueOf(h.type)) {
              HistoryType.DRAFT -> {
                val subj = h.output.lineSequence().firstOrNull().orEmpty()
                vm.saveDraft(EmailDraft(subject = subj, body = h.output.substringAfter("\n").trim())) { nav.go(Routes.editor(it)) }
              }
              HistoryType.SUMMARY -> { vm.setPrefill(Prefill("summarize", h.input)); nav.go(Routes.SUMMARIZE) }
              HistoryType.REPLY -> { vm.setPrefill(Prefill("reply", h.input)); nav.go(Routes.REPLY) }
              HistoryType.REWRITE -> { vm.setPrefill(Prefill("rewrite", h.input)); nav.go(Routes.REWRITE) }
              HistoryType.TRANSLATION -> { vm.setPrefill(Prefill("translate", h.input)); nav.go(Routes.TRANSLATE) }
            }
          }, Modifier.weight(1f), Icons.Filled.Edit)
          SoftButton("Delete", { vm.deleteHistory(h.id); nav.back() }, Modifier.weight(1f), Icons.Filled.Delete, danger = true)
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}
