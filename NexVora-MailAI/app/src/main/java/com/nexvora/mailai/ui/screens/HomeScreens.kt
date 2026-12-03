package com.nexvora.mailai.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexvora.mailai.domain.HistoryType
import com.nexvora.mailai.ui.MailAiViewModel
import com.nexvora.mailai.ui.components.GlassCard
import com.nexvora.mailai.ui.components.GradientButton
import com.nexvora.mailai.ui.components.SectionLabel
import com.nexvora.mailai.ui.components.SoftButton
import com.nexvora.mailai.ui.components.ToolTopBar
import com.nexvora.mailai.ui.nav.NavActions
import com.nexvora.mailai.ui.nav.Routes
import com.nexvora.mailai.ui.nav.rememberActiveModel
import com.nexvora.mailai.ui.theme.LocalNx
import com.nexvora.mailai.ui.theme.Nx
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Vector-drawn NexVora MailAI mark: gradient envelope with a sparkle. */
@Composable
fun NexLogo(size: Dp = 96.dp, modifier: Modifier = Modifier) {
  Canvas(modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val brush = Brush.linearGradient(listOf(Nx.Purple, Nx.Cyan), Offset(0f, 0f), Offset(w, h))
    // Envelope body
    drawRoundRect(brush, Offset(w * 0.08f, h * 0.28f), androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.58f), androidx.compose.ui.geometry.CornerRadius(w * 0.1f))
    // Flap
    val flap = Path().apply {
      moveTo(w * 0.12f, h * 0.34f); lineTo(w * 0.5f, h * 0.64f); lineTo(w * 0.88f, h * 0.34f)
    }
    drawPath(flap, Color(0xFF080914), style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.05f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    // Sparkle
    val cx = w * 0.82f; val cy = h * 0.2f; val r = w * 0.16f
    val spark = Path().apply {
      moveTo(cx, cy - r); quadraticTo(cx, cy, cx + r, cy); quadraticTo(cx, cy, cx, cy + r)
      quadraticTo(cx, cy, cx - r, cy); quadraticTo(cx, cy, cx, cy - r); close()
    }
    drawPath(spark, Color.White)
  }
}

@Composable
fun SplashScreen(onFinished: () -> Unit) {
  val alpha = remember { Animatable(0f) }
  val scale = remember { Animatable(0.8f) }
  LaunchedEffect(Unit) {
    launch { alpha.animateTo(1f, tween(700)) }
    launch { scale.animateTo(1f, tween(700)) }
    delay(1500)
    onFinished()
  }
  Box(
    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1A0B45), Nx.Background, Color(0xFF05060F)))),
    contentAlignment = Alignment.Center,
  ) {
    Column(Modifier.alpha(alpha.value).scale(scale.value), horizontalAlignment = Alignment.CenterHorizontally) {
      NexLogo(120.dp)
      Spacer(Modifier.height(16.dp))
      Row {
        Text("NexVora ", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Text("MailAI", color = Nx.Cyan, fontSize = 34.sp, fontWeight = FontWeight.Bold)
      }
      Text("Smart Email Assistant", color = Nx.TextSecondary, fontSize = 16.sp)
    }
    Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp).alpha(alpha.value), horizontalAlignment = Alignment.CenterHorizontally) {
      Text("🚀 NexVora Lab's Ofc — Building The Future! 💜", color = Nx.TextSecondary, fontSize = 12.sp)
    }
  }
}

private data class OnboardPage(val icon: ImageVector, val title: String, val body: String)

private val onboardPages =
  listOf(
    OnboardPage(Icons.Filled.Edit, "AI Email Drafting", "Describe what you need and get a complete email with subject and body, in your tone and language."),
    OnboardPage(Icons.Filled.Summarize, "Smart Summarization", "Turn long emails into short summaries, key points, action items and deadlines."),
    OnboardPage(Icons.Filled.Reply, "Intelligent Replies", "Get professional, friendly and short reply suggestions. You decide what to send."),
    OnboardPage(Icons.Filled.AutoFixHigh, "Professional Rewriting", "Polish tone, fix grammar, simplify or expand any text in one tap."),
  )

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
  val pager = rememberPagerState(pageCount = { onboardPages.size })
  val scope = rememberCoroutineScope()
  val c = LocalNx.current
  Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1A0B45), Nx.Background)))) {
    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
      TextButton(onClick = onDone) { Text("Skip", color = Nx.TextSecondary) }
    }
    HorizontalPager(pager, Modifier.weight(1f)) { i ->
      val p = onboardPages[i]
      Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(130.dp).clip(CircleShape).background(Nx.Accent), contentAlignment = Alignment.Center) {
          Icon(p.icon, null, tint = Color.White, modifier = Modifier.size(64.dp))
        }
        Spacer(Modifier.height(32.dp))
        Text(p.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(p.body, color = Nx.TextSecondary, fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 24.sp)
      }
    }
    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.Center) {
      repeat(onboardPages.size) { i ->
        Box(Modifier.padding(4.dp).size(if (pager.currentPage == i) 22.dp else 8.dp, 8.dp).clip(CircleShape).background(if (pager.currentPage == i) Nx.Cyan else Color(0x44FFFFFF)))
      }
    }
    val last = pager.currentPage == onboardPages.size - 1
    GradientButton(
      text = if (last) "Get Started" else "Next",
      onClick = { if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
      modifier = Modifier.fillMaxWidth().padding(24.dp),
    )
    Text("Everything runs on your device. No account needed.", color = c.textDim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp))
  }
}

@Composable
private fun ToolCard(title: String, icon: ImageVector, brush: Brush, modifier: Modifier, onClick: () -> Unit) {
  Column(
    modifier.height(104.dp).clip(RoundedCornerShape(20.dp)).background(brush).clickable(onClick = onClick).padding(14.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(icon, null, tint = Color.White, modifier = Modifier.size(34.dp))
    Spacer(Modifier.height(8.dp))
    Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, fontSize = 15.sp)
  }
}

@Composable
private fun ToolGrid(nav: NavActions) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      ToolCard("Email\nDrafting", Icons.Filled.Edit, Nx.PurpleCard, Modifier.weight(1f)) { nav.go(Routes.DRAFT) }
      ToolCard("Summarize\nEmail", Icons.Filled.Summarize, Nx.CyanCard, Modifier.weight(1f)) { nav.go(Routes.SUMMARIZE) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      ToolCard("Smart\nReply", Icons.Filled.Reply, Nx.BlueCard, Modifier.weight(1f)) { nav.go(Routes.REPLY) }
      ToolCard("Professional\nRewrite", Icons.Filled.AutoFixHigh, Nx.MagentaCard, Modifier.weight(1f)) { nav.go(Routes.REWRITE) }
    }
  }
}

@Composable
fun HomeScreen(vm: MailAiViewModel, nav: NavActions) {
  val c = LocalNx.current
  val settings by vm.settings.collectAsStateWithLifecycle()
  val active = rememberActiveModel(vm)
  val drafts by vm.repo.recentDrafts(3).collectAsStateWithLifecycle(emptyList())
  val recent by vm.repo.recentHistory(4).collectAsStateWithLifecycle(emptyList())
  var showPro by remember { mutableStateOf(false) }
  val df = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
    Spacer(Modifier.height(12.dp).statusBarsPadding())
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
      NexLogo(72.dp)
      Row {
        Text("NexVora ", color = c.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("MailAI", color = Nx.Cyan, fontSize = 28.sp, fontWeight = FontWeight.Bold)
      }
      Text("Smart Email Assistant", color = Nx.Cyan, fontSize = 15.sp)
      Spacer(Modifier.height(8.dp))
      Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Nx.AccentVertical).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text("Write Smarter. Reply Better. Save Time.", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
      }
    }
    Spacer(Modifier.height(14.dp))
    GlassCard(Modifier.fillMaxWidth()) {
      Text(if (settings.userName.isBlank()) "👋 Hello!" else "👋 Hello, ${settings.userName}!", color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(4.dp))
      if (active != null) {
        Text("Your AI Email Assistant is ready.", color = c.textDim, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clip(RoundedCornerShape(50)).background(Nx.Success.copy(alpha = 0.18f)).padding(horizontal = 12.dp, vertical = 6.dp)) {
          Box(Modifier.size(8.dp).clip(CircleShape).background(Nx.Success))
          Text("  On-device AI ready · ${active.displayName.ifBlank { active.name }}", color = c.text, fontSize = 12.sp)
        }
      } else {
        Text("Download an on-device model to start. After that everything works offline.", color = c.textDim, fontSize = 14.sp)
        Spacer(Modifier.height(10.dp))
        GradientButton("Download a model", { nav.go(Routes.MODELS) }, Modifier.fillMaxWidth(), icon = Icons.Filled.Download)
      }
    }
    Spacer(Modifier.height(14.dp))
    ToolGrid(nav)

    SectionLabel("Recent Activity")
    if (recent.isEmpty()) {
      Text("Nothing yet. Results you generate are saved on this device only.", color = c.textDim, fontSize = 13.sp)
    } else {
      recent.forEach { h ->
        GlassCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { nav.go(Routes.historyItem(h.id)) }) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Mail, null, tint = Nx.Cyan, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
              Text(h.title.ifBlank { HistoryType.valueOf(h.type).label }, color = c.text, maxLines = 1, fontSize = 14.sp)
              Text(HistoryType.valueOf(h.type).label.removeSuffix("s"), color = c.textDim, fontSize = 12.sp)
            }
            Text(df.format(Date(h.createdAt)), color = c.textDim, fontSize = 11.sp)
          }
        }
      }
      Text("View All →", color = Nx.Cyan, fontSize = 13.sp, modifier = Modifier.clickable { nav.go(Routes.HISTORY) }.padding(vertical = 4.dp))
    }

    SectionLabel("Recent Drafts")
    if (drafts.isEmpty()) {
      Text("No saved drafts yet.", color = c.textDim, fontSize = 13.sp)
    } else {
      drafts.forEach { d ->
        GlassCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { nav.go(Routes.editor(d.id)) }) {
          Text(d.subject.ifBlank { "(No subject)" }, color = c.text, fontWeight = FontWeight.SemiBold, maxLines = 1)
          Text(d.body, color = c.textDim, fontSize = 13.sp, maxLines = 2)
        }
      }
    }

    SectionLabel("AI Models")
    GlassCard(Modifier.fillMaxWidth(), onClick = { nav.go(Routes.MODELS) }) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Download, null, tint = Nx.Cyan)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
          Text("Model Center", color = c.text, fontWeight = FontWeight.SemiBold)
          Text("Download, switch or delete on-device models", color = c.textDim, fontSize = 12.sp)
        }
      }
    }

    SectionLabel("NexVora Pro")
    GlassCard(Modifier.fillMaxWidth(), onClick = { showPro = true }) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.WorkspacePremium, null, tint = Color(0xFFFFC53D))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
          Text("All features are free in v1.0.0", color = c.text, fontWeight = FontWeight.SemiBold)
          Text("Tap to see what's planned", color = c.textDim, fontSize = 12.sp)
        }
      }
    }
    Spacer(Modifier.height(16.dp))
  }
  if (showPro) {
    AlertDialog(
      onDismissRequest = { showPro = false },
      confirmButton = { TextButton({ showPro = false }) { Text("OK") } },
      title = { Text("NexVora Pro") },
      text = {
        Text(
          "Version 1.0.0 has no paid tier and no purchases: every feature you see is free and works offline.\n\n" +
            "Planned for the future (not available yet): optional Gmail connection to import threads and create drafts, " +
            "always with your explicit permission. MailAI will never send an email on its own."
        )
      },
    )
  }
}

@Composable
fun ToolsScreen(nav: NavActions) {
  val c = LocalNx.current
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    ToolTopBar("AI Tools", "Everything runs on your device")
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      ToolGrid(nav)
      ToolRow("Email Templates", "12 categories, editable and AI-ready", Icons.Filled.Description) { nav.go(Routes.TEMPLATES) }
      ToolRow("Translation", "English ⇄ বাংলা and more", Icons.Filled.Translate) { nav.go(Routes.TRANSLATE) }
      ToolRow("Model Center", "Download and switch on-device AI models", Icons.Filled.AutoAwesome) { nav.go(Routes.MODELS) }
      ToolRow("Draft Editor", "Write or edit a draft by hand", Icons.Filled.EditNote) { nav.go(Routes.editor(0)) }
      Text("Never sends email automatically. You copy or share the result.", color = c.textDim, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
    }
  }
}

@Composable
private fun ToolRow(title: String, sub: String, icon: ImageVector, onClick: () -> Unit) {
  val c = LocalNx.current
  GlassCard(Modifier.fillMaxWidth(), onClick = onClick) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Nx.Accent), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White)
      }
      Column(Modifier.weight(1f).padding(start = 12.dp)) {
        Text(title, color = c.text, fontWeight = FontWeight.SemiBold)
        Text(sub, color = c.textDim, fontSize = 12.sp)
      }
    }
  }
}
