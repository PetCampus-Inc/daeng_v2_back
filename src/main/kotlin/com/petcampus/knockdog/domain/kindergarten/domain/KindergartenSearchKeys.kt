package com.petcampus.knockdog.domain.kindergarten.domain

import java.text.Normalizer
import java.util.Locale

object KindergartenSearchKeys {
    private const val INITIALS = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
    private const val SYLLABLES_PER_INITIAL = 21 * 28
    private val SHOWN_ON_MAP = setOf("KINDERGARTEN", "DAYCARE")
    private val WHITESPACE = Regex("\\s+")

    fun normalize(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFKC).trim().lowercase(Locale.KOREAN)

    fun chosung(text: String): String =
        text
            .map { if (it in '가'..'힣') INITIALS[(it - '가') / SYLLABLES_PER_INITIAL] else it }
            .joinToString("")
            .replace(WHITESPACE, "")

    fun isShownOnMap(categories: List<String>): Boolean = categories.any { it.trim().uppercase() in SHOWN_ON_MAP }
}
