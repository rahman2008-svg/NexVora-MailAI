package com.nexvora.mailai

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Application entry point. Hilt graph root. No analytics, no crash reporters, no network at start. */
@HiltAndroidApp class MailAiApplication : Application()
