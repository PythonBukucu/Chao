package com.chao.mandarin.data.local.db

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ChaoDatabase =
        Room.databaseBuilder(context, ChaoDatabase::class.java, "chao_mandarin.db")
            .fallbackToDestructiveMigration(dropAllTables = false)
            .build()

    @Provides
    fun provideSessionDao(db: ChaoDatabase): SessionDao = db.sessionDao()

    @Provides
    fun provideVocabDao(db: ChaoDatabase): VocabDao = db.vocabDao()

    @Provides
    fun provideMistakeDao(db: ChaoDatabase): MistakeDao = db.mistakeDao()
}
