package com.nexvora.mailai.ai

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mail
import androidx.compose.runtime.Composable
import com.google.ai.edge.gallery.customtasks.common.CustomTask
import com.google.ai.edge.gallery.data.Category
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.Task
import com.google.ai.edge.gallery.ui.llmchat.LlmChatModelHelper
import com.google.ai.edge.litertlm.Contents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * The single task NexVora MailAI registers with the reused Google AI Edge Gallery model-management
 * layer (allowlist, downloads, storage, LiteRT-LM engine).
 *
 * Models are picked from the bundled allowlist BY NAME ([MODEL_NAMES]); only text-capable LiteRT-LM
 * models from that allowlist are offered. Nothing is invented: names, repositories, commit hashes
 * and sizes all come from assets/model_allowlist.json.
 */
class MailAiTask(context: Context) : CustomTask {
  override val task: Task =
    Task(
      id = TASK_ID,
      label = "NexVora MailAI",
      category = Category.LLM,
      icon = Icons.Filled.Mail,
      models = mutableListOf(),
      modelNames = MODEL_NAMES,
      description = "On-device email drafting, summarizing, replying and rewriting.",
      shortDescription = "Smart Email Assistant",
    )

  override val keepModelAlive: Boolean
    get() = true

  override fun initializeModelFn(
    context: Context,
    coroutineScope: CoroutineScope,
    model: Model,
    systemInstruction: Contents?,
    onDone: (error: String) -> Unit,
  ) {
    coroutineScope.launch(Dispatchers.Default) {
      // Text only: no image or audio input is needed for email work.
      LlmChatModelHelper.initialize(
        context = context,
        model = model,
        taskId = task.id,
        supportImage = false,
        supportAudio = false,
        onDone = onDone,
        systemInstruction = null,
        coroutineScope = coroutineScope,
      )
    }
  }

  override fun cleanUpModelFn(
    context: Context,
    coroutineScope: CoroutineScope,
    model: Model,
    onDone: () -> Unit,
  ) {
    if (model.instance == null) {
      onDone()
    } else {
      LlmChatModelHelper.cleanUp(model = model, onDone = onDone)
    }
  }

  /** Not used: MailAI draws its own UI (see ui/screens). */
  @Composable override fun MainScreen(data: Any) {}

  companion object {
    const val TASK_ID = "nexvora_mailai"

    /** Allowlist model names offered in the Model Center, smallest/lightest first. */
    val MODEL_NAMES =
      listOf(
        "Gemma3-1B-IT",
        "Qwen2.5-1.5B-Instruct",
        "Gemma-3n-E2B-it",
        "Gemma-4-E2B-it",
        "Gemma-3n-E4B-it",
        "Gemma-4-E4B-it",
      )
  }
}
