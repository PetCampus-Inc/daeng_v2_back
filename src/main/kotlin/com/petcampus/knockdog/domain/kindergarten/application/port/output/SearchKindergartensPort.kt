package com.petcampus.knockdog.domain.kindergarten.application.port.output

import com.petcampus.knockdog.domain.kindergarten.domain.GeoArea
import com.petcampus.knockdog.domain.kindergarten.domain.GeoPoint
import com.petcampus.knockdog.domain.kindergarten.domain.Kindergarten
import com.petcampus.knockdog.domain.kindergarten.domain.KindergartenBusinessHour
import com.petcampus.knockdog.domain.kindergarten.domain.RegionGroup
import com.petcampus.knockdog.domain.kindergarten.domain.RegionQuery
import com.petcampus.knockdog.domain.kindergarten.domain.ServiceTag

sealed interface SearchText {
    data class ExactName(
        val normalized: String,
    ) : SearchText

    data class Region(
        val query: RegionQuery,
    ) : SearchText

    data class Similar(
        val normalized: String,
        val chosung: String,
    ) : SearchText
}

data class SearchCriteria(
    val area: GeoArea? = null,
    val sidoCode: String? = null,
    val tags: List<ServiceTag> = emptyList(),
    val text: SearchText? = null,
    val ids: List<Long>? = null,
    val excludedId: Long? = null,
)

data class KindergartenMatch(
    val id: Long,
    val point: GeoPoint,
    val distanceKm: Double,
)

data class MatchSummary(
    val count: Int,
    val bounds: GeoArea?,
)

enum class AggregationLevel { SIDO, SIGUNGU }

data class RegionCount(
    val code: String,
    val count: Int,
    val center: GeoPoint,
)

data class PlaceName(
    val id: String,
    val name: String,
    val address: String,
    val categories: List<String>,
    val point: GeoPoint,
)

interface SearchKindergartensPort {
    fun findByNamePrefix(prefix: String): List<PlaceName>

    fun findRegionGroups(): List<RegionGroup>

    fun findMatches(
        criteria: SearchCriteria,
        origin: GeoPoint,
        offset: Int = 0,
        limit: Int? = null,
    ): List<KindergartenMatch>

    fun summarize(criteria: SearchCriteria): MatchSummary

    fun aggregate(
        criteria: SearchCriteria,
        level: AggregationLevel,
    ): List<RegionCount>

    fun existsInRegion(query: RegionQuery): Boolean

    fun findByIds(ids: List<Long>): List<Kindergarten>

    fun findBusinessHours(ids: List<Long>): Map<Long, List<KindergartenBusinessHour>>
}
