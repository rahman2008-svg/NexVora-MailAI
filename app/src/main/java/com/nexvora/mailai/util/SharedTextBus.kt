package com.nexvora.mailai.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds plain text shared into MailAI from another Android app.
 * The UI consumes it after showing the user an action dialog.
 */
object SharedTextBus {
    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    fun post(text: String) {
        if (text.isNotBlank()) {
            _pending.value = text
        }
    }

    fun consume() {
        _pending.value = null
    }
}
