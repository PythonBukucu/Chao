package com.chao.mandarin.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        SessionEntity::class,
        MessageEntity::class,
        VocabCardEntity::class,
        MistakeLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class ChaoDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun vocabDao(): VocabDao
    abstract fun mistakeDao(): MistakeDao
}
