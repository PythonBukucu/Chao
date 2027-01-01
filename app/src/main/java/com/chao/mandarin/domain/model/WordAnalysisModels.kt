package com.chao.mandarin.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class CharacterComponent(
    val char: String = "",
    val pinyin: String = "",
    val radical: String = "",
    val meaningTr: String = "",
    val meaningEn: String = ""
) {
    fun meaning(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> meaningTr.ifBlank { meaningEn }
        AppLanguage.ENGLISH -> meaningEn.ifBlank { meaningTr }
    }
}

@Serializable
data class WordExample(
    val hanzi: String = "",
    val pinyin: String = "",
    val translationTr: String = "",
    val translationEn: String = ""
) {
    fun translation(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> translationTr.ifBlank { translationEn }
        AppLanguage.ENGLISH -> translationEn.ifBlank { translationTr }
    }
}

@Serializable
data class WordAiAnalysis(
    val simplified: String,
    val pinyin: String = "",
    val partOfSpeechTr: String = "",
    val partOfSpeechEn: String = "",
    val coreMeaningTr: String = "",
    val coreMeaningEn: String = "",
    val roleInSentenceTr: String = "",
    val roleInSentenceEn: String = "",
    val components: List<CharacterComponent> = emptyList(),
    val synonymNoteTr: String = "",
    val synonymNoteEn: String = "",
    val examples: List<WordExample> = emptyList(),
    val cachedFromDb: Boolean = false
) {
    fun partOfSpeech(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> partOfSpeechTr.ifBlank { partOfSpeechEn }
        AppLanguage.ENGLISH -> partOfSpeechEn.ifBlank { partOfSpeechTr }
    }

    fun coreMeaning(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> coreMeaningTr.ifBlank { coreMeaningEn }
        AppLanguage.ENGLISH -> coreMeaningEn.ifBlank { coreMeaningTr }
    }

    fun roleInSentence(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> roleInSentenceTr.ifBlank { roleInSentenceEn }
        AppLanguage.ENGLISH -> roleInSentenceEn.ifBlank { roleInSentenceTr }
    }

    fun synonymNote(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> synonymNoteTr.ifBlank { synonymNoteEn }
        AppLanguage.ENGLISH -> synonymNoteEn.ifBlank { synonymNoteTr }
    }
}
