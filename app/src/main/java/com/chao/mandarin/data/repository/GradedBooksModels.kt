package com.chao.mandarin.data.repository

import com.chao.mandarin.domain.model.AppLanguage
import com.chao.mandarin.domain.model.ChineseSegment
import kotlinx.serialization.Serializable

enum class BookIllustrationTheme {
    // HSK 1 (10 original everyday stories)
    FOX_GREETING,
    FAMILY_DINNER,
    FRUIT_MARKET,
    SUNNY_PARK,
    TEA_HOUSE,
    CAT_HOME,
    STUDY_DESK,
    TRAIN_CITY,
    BIRTHDAY_CAKE,
    RAINY_BUS,

    // HSK 2 (5 public-domain fables/legends + 5 daily-life stories)
    RIVER_PONY,
    CROW_PITCHER,
    TORTOISE_HARE,
    SHARING_PEARS,
    IRON_NEEDLE,
    HIGH_SPEED_RAIL,
    TAIJI_PARK,
    RED_BICYCLE,
    MOUNTAIN_HIKE,
    DUMPLING_EVE
}

data class RawBookPage(
    val pageNumber: Int,
    val hanzi: String,
    val translationTr: String,
    val translationEn: String
)

data class SegmentedBookPage(
    val pageNumber: Int,
    val hanzi: String,
    val segments: List<ChineseSegment>,
    val translationTr: String,
    val translationEn: String
) {
    fun translation(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> translationTr
        AppLanguage.ENGLISH -> translationEn
    }
}

data class GradedBook(
    val id: String,
    val hskLevel: Int,
    val titleHanzi: String,
    val titlePinyin: String,
    val titleTr: String,
    val titleEn: String,
    val summaryTr: String,
    val summaryEn: String,
    val illustrationTheme: BookIllustrationTheme,
    val isPublicDomainFable: Boolean = false,
    val pages: List<RawBookPage>
) {
    fun title(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> titleTr
        AppLanguage.ENGLISH -> titleEn
    }

    fun summary(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> summaryTr
        AppLanguage.ENGLISH -> summaryEn
    }
}

@Serializable
data class BookProgressState(
    val currentPage: Int = 1,
    val completed: Boolean = false,
    val lastReadEpochMs: Long = 0L
)
