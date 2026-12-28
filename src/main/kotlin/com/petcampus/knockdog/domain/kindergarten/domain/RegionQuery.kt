package com.petcampus.knockdog.domain.kindergarten.domain

data class RegionQuery(
    val sidoCode: String?,
    val district: String?,
    val dong: String?,
) {
    companion object {
        private val DONG = Regex("^[가-힣]+(\\d*동|동\\d+가|\\d+가|읍|면)$")
        private val DISTRICT_SUFFIXES = listOf("구", "시", "군")
        private val WHITESPACE = Regex("\\s+")

        fun parse(query: String): RegionQuery? {
            val tokens = query.trim().split(WHITESPACE)
            val sidoCode = if (tokens.size > 1) sidoCodeOf(tokens.first()) else null
            val parts = if (sidoCode != null) tokens.drop(1) else tokens
            return when {
                parts.size == 1 && parts[0].endsWith("구") -> RegionQuery(sidoCode, parts[0], null)
                parts.size == 1 && DONG.matches(parts[0]) -> RegionQuery(sidoCode, null, parts[0])
                parts.size == 2 && isDistrict(parts[0]) && DONG.matches(parts[1]) -> RegionQuery(sidoCode, parts[0], parts[1])
                else -> null
            }
        }

        private fun isDistrict(part: String) = DISTRICT_SUFFIXES.any { part.endsWith(it) }

        private fun sidoCodeOf(token: String): String? {
            val code = AdministrativeRegions.sidoCode(token)
            val region = AdministrativeRegions.sido(code) ?: return null
            return code.takeIf { token == region.shortName || token.startsWith(region.shortName) && token.length > 3 }
        }
    }
}
