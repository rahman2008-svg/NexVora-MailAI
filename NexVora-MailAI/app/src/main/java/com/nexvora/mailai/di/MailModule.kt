package com.nexvora.mailai.di

import android.content.Context
import androidx.room.Room
import com.google.ai.edge.gallery.customtasks.common.CustomTask
import com.nexvora.mailai.ai.MailAiTask
import com.nexvora.mailai.data.db.MailDatabase
import com.nexvora.mailai.data.prefs.MailPreferences
import com.nexvora.mailai.data.repo.MailRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MailModule {
  @Provides
  @Singleton
  fun provideDatabase(@ApplicationContext context: Context): MailDatabase =
    Room.databaseBuilder(context, MailDatabase::class.java, MailDatabase.NAME)
      .addMigrations(*MailDatabase.MIGRATIONS)
      .build()

  @Provides
  @Singleton
  fun provideRepository(db: MailDatabase): MailRepository =
    MailRepository(db.draftDao(), db.historyDao(), db.templateDao(), db.preferenceDao())

  @Provides
  @Singleton
  fun providePreferences(@ApplicationContext context: Context): MailPreferences =
    MailPreferences(context)

  /** Registers the MailAI task with the reused model-management infrastructure. */
  @Provides
  @IntoSet
  fun provideMailAiTask(@ApplicationContext context: Context): CustomTask = MailAiTask(context)
}
