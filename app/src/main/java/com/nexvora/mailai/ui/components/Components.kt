package com.nexvora.mailai.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexvora.mailai.ui.theme.LocalNx
import com.nexvora.mailai.ui.theme.Nx

fun copyToClipboard(context: Context, text: String, label: String = "NexVora MailAI") {
  val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
  cm.setPrimaryClip(ClipData.newPlainText(label, text))
  Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
}

/** Opens the system share sheet. The user chooses where the text goes; the app never sends mail. */
fun shareText(context: Context, text: String, subject: String? = null) {
  val send =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, text)
      subject?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
    }
  context.startActivity(Intent.createChooser(send, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

@Composable
fun NxBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
  val c = LocalNx.current
  val brush =
    if (c.isDark) Brush.verticalGradient(listOf(Color(0xFF120A2E), Nx.Background, Nx.Background))
    else Brush.verticalGradient(listOf(Color(0xFFEDE7FF), c.background))
  Box(modifier.fillMaxSize().background(brush)) { content() }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val c = LocalNx.current
  val shape = RoundedCornerShape(20.dp)
  val base = modifier.clip(shape).background(c.card).border(BorderStroke(1.dp, c.cardBorder), shape)
  Column(
    (if (onClick != null) base.clickable(onClick = onClick) else base).padding(16.dp),
    content = content,
  )
}

@Composable
fun GradientButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  loading: Boolean = false,
  brush: Brush = Nx.Accent,
) {
  val shape = RoundedCornerShape(16.dp)
  Box(
    modifier
      .height(52.dp)
      .clip(shape)
      .background(if (enabled) brush else Brush.horizontalGradient(listOf(Color(0xFF3A3D55), Color(0xFF3A3D55))))
      .clickable(enabled = enabled && !loading, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
      else if (icon != null) Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
      Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
  }
}

@Composable
fun SoftButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  danger: Boolean = false,
) {
  val c = LocalNx.current
  val shape = RoundedCornerShape(14.dp)
  val tint = if (danger) Nx.Error else if (c.isDark) Color.White else Nx.Purple
  Box(
    modifier
      .height(46.dp)
      .clip(shape)
      .background(if (danger) Nx.Error.copy(alpha = 0.12f) else Nx.Purple.copy(alpha = if (c.isDark) 0.28f else 0.10f))
      .border(BorderStroke(1.dp, if (danger) Nx.Error.copy(alpha = 0.5f) else Nx.Purple.copy(alpha = 0.5f)), shape)
      .clickable(enabled = enabled, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      if (icon != null) Icon(icon, null, tint = tint.copy(alpha = if (enabled) 1f else 0.4f), modifier = Modifier.size(18.dp))
      Text(text, color = tint.copy(alpha = if (enabled) 1f else 0.4f), fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1)
    }
  }
}

@Composable
fun NxChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val c = LocalNx.current
  val shape = RoundedCornerShape(50)
  Row(
    modifier
      .clip(shape)
      .background(if (selected) Nx.Purple else c.card)
      .border(BorderStroke(1.dp, if (selected) Nx.Cyan.copy(alpha = 0.7f) else c.cardBorder), shape)
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(label, color = if (selected) Color.White else c.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
  }
}

@Composable
fun NxField(
  value: String,
  onChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
  label: String? = null,
  minLines: Int = 1,
  maxLines: Int = if (minLines > 1) 12 else 1,
  leading: ImageVector? = null,
) {
  val c = LocalNx.current
  OutlinedTextField(
    value = value,
    onValueChange = onChange,
    modifier = modifier.fillMaxWidth(),
    label = label?.let { { Text(it) } },
    placeholder = { Text(placeholder, color = c.textDim.copy(alpha = 0.7f)) },
    leadingIcon = leading?.let { { Icon(it, null, tint = c.textDim) } },
    minLines = minLines,
    maxLines = maxLines,
    shape = RoundedCornerShape(16.dp),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Nx.Cyan,
        unfocusedBorderColor = c.cardBorder,
        focusedTextColor = c.text,
        unfocusedTextColor = c.text,
        cursorColor = Nx.Cyan,
        focusedContainerColor = c.card,
        unfocusedContainerColor = c.card,
        focusedLabelColor = Nx.Cyan,
        unfocusedLabelColor = c.textDim,
      ),
  )
}

@Composable
fun ToolTopBar(
  title: String,
  subtitle: String? = null,
  onBack: (() -> Unit)? = null,
  trailing: @Composable (() -> Unit)? = null,
) {
  val c = LocalNx.current
  Row(
    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (onBack != null) {
      IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = c.text) }
    } else Box(Modifier.size(12.dp))
    Column(Modifier.weight(1f).padding(start = 4.dp)) {
      Text(title, color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
      if (subtitle != null) Text(subtitle, color = c.textDim, fontSize = 13.sp)
    }
    trailing?.invoke()
  }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
  Text(text, color = LocalNx.current.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = modifier.padding(top = 14.dp, bottom = 6.dp))
}

@Composable
fun Banner(text: String, error: Boolean = false, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
  val tint = if (error) Nx.Error else Color(0xFFFFB020)
  Row(
    modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.14f))
      .border(BorderStroke(1.dp, tint.copy(alpha = 0.5f)), RoundedCornerShape(14.dp)).padding(12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(Icons.Filled.Warning, null, tint = tint, modifier = Modifier.size(20.dp))
    Text(text, color = LocalNx.current.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
    action?.invoke()
  }
}

/** Shown on every AI screen when no downloaded model is active. */
@Composable
fun NoModelBanner(onOpenModels: () -> Unit, modifier: Modifier = Modifier) {
  Banner(
    "No AI model is active yet. Download one in Model Center (works offline afterwards).",
    modifier = modifier,
    action = { SoftButton("Open", onOpenModels, Modifier.size(width = 72.dp, height = 38.dp)) },
  )
}

/** Titled result block with Copy and Share. */
@Composable
fun ResultCard(
  title: String,
  text: String,
  modifier: Modifier = Modifier,
  accent: Color = Nx.Cyan,
  extra: @Composable (() -> Unit)? = null,
) {
  val ctx = androidx.compose.ui.platform.LocalContext.current
  val c = LocalNx.current
  GlassCard(modifier.fillMaxWidth()) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(Modifier.size(10.dp).clip(CircleShape).background(accent))
      Text(title, color = c.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 8.dp))
      IconButton(onClick = { copyToClipboard(ctx, text) }) { Icon(Icons.Filled.ContentCopy, "Copy", tint = c.textDim) }
      IconButton(onClick = { shareText(ctx, text) }) { Icon(Icons.Filled.Share, "Share", tint = c.textDim) }
    }
    androidx.compose.foundation.text.selection.SelectionContainer {
      Text(text, color = c.text, fontSize = 15.sp, lineHeight = 22.sp)
    }
    extra?.invoke()
  }
}

@Composable
fun BrandFooter(modifier: Modifier = Modifier) {
  val c = LocalNx.current
  Column(modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Text("🚀 NexVora Lab's Ofc", color = c.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    Text("Building The Future! 💜", color = c.textDim, fontSize = 11.sp)
  }
}

fun wordCount(text: String): Int = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }

fun formatBytes(bytes: Long): String {
  val gb = bytes / 1_073_741_824.0
  return if (gb >= 1.0) String.format("%.2f GB", gb) else String.format("%.0f MB", bytes / 1_048_576.0)
}
