package com.petcampus.knockdog.domain.kindergarten.domain

data class RegionGroup(
    val sidoCode: String,
    val sigungu: String,
    val legalDong: String,
    val adminDong: String?,
    val count: Int,
    val latSum: Double,
    val lngSum: Double,
) {
    val district: String
        get() = sigungu.trim().substringAfterLast(" ")
    val gu: String?
        get() = district.takeIf { it.endsWith("구") }
}

data class RegionSuggestion(
    val label: String,
    val count: Int,
    val center: GeoPoint,
    val zoom: Int,
) {
    fun matches(query: String): Boolean {
        val labelTokens = label.split(WHITESPACE)
        val queryTokens = query.trim().split(WHITESPACE)
        if (queryTokens.size == 1) return labelTokens.last().startsWith(queryTokens.first())
        val last = queryTokens.lastIndex
        return (0 until labelTokens.size - last).any { start ->
            labelTokens[start + last].startsWith(queryTokens[last]) &&
                (0 until last).all { labelTokens[start + it] == queryTokens[it] }
        }
    }

    companion object {
        private const val GU_ZOOM = 12
        private const val DONG_ZOOM = 14
        private val WHITESPACE = Regex("\\s+")

        fun from(groups: List<RegionGroup>): List<RegionSuggestion> {
            val sidosByGu = groups.filter { it.gu != null }.groupBy({ it.gu }, { it.sidoCode }).mapValues { it.value.toSet() }

            fun prefixed(
                label: String,
                group: RegionGroup,
            ): String {
                val shared = sidosByGu[label.substringBefore(" ")].orEmpty().size > 1
                val sido = AdministrativeRegions.sido(group.sidoCode)?.shortName
                return if (shared && sido != null) "$sido $label" else label
            }

            val gus =
                groups
                    .filter { it.gu != null }
                    .groupBy { prefixed(requireNotNull(it.gu), it) }
                    .map { (label, members) -> suggestion(label, members.sumOf { it.count }, members, GU_ZOOM) }
            val dongs =
                groups
                    .groupBy { prefixed("${it.district} ${it.legalDong}", it) }
                    .map { (label, members) ->
                        val first = members.first()
                        val count =
                            groups
                                .filter { it.district == first.district }
                                .filter { it.legalDong == first.legalDong || it.adminDong == first.legalDong }
                                .filter { label.startsWith(first.district) || it.sidoCode == first.sidoCode }
                                .sumOf { it.count }
                        suggestion(label, count, members, DONG_ZOOM)
                    }
            return gus + dongs
        }

        private fun suggestion(
            label: String,
            count: Int,
            members: List<RegionGroup>,
            zoom: Int,
        ): RegionSuggestion {
            val places = members.sumOf { it.count }
            val center = GeoPoint(members.sumOf { it.latSum } / places, members.sumOf { it.lngSum } / places)
            return RegionSuggestion(label, count, center, zoom)
        }
    }
}
