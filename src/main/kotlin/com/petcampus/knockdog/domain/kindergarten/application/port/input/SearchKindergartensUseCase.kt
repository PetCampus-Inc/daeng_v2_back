package com.petcampus.knockdog.domain.kindergarten.application.port.input

import com.petcampus.knockdog.domain.kindergarten.application.port.output.AggregationLevel
import com.petcampus.knockdog.domain.kindergarten.application.port.output.RegionCount
import com.petcampus.knockdog.domain.kindergarten.domain.GeoArea
import com.petcampus.knockdog.domain.kindergarten.domain.GeoPoint
import com.petcampus.knockdog.domain.kindergarten.domain.Kindergarten
import com.petcampus.knockdog.domain.kindergarten.domain.ServiceTag

data class KindergartenSearchQuery(
    val origin: GeoPoint,
    val bounds: GeoArea?,
    val distanceKm: Int,
    val keyword: String?,
    val tags: List<ServiceTag>,
    val regionCode: String?,
)

data class KindergartenDistance(
    val kindergarten: Kindergarten,
    val distanceKm: Double,
)

data class KindergartenSearchPage(
    val exact: KindergartenDistance?,
    val items: List<KindergartenDistance>,
    val listCount: Int,
    val page: Int,
    val size: Int,
    val searched: Boolean,
) {
    val exactCount: Int
        get() = if (exact == null) 0 else 1
    val nearbyCount: Int
        get() = if (searched) listCount else 0
    val totalCount: Int
        get() = exactCount + listCount
    val totalPage: Int
        get() = (totalCount + size - 1) / size
    val hasNext: Boolean
        get() = page < totalPage
}

data class KindergartenAggregation(
    val level: AggregationLevel?,
    val regions: List<RegionCount>,
    val bounds: GeoArea?,
    val empty: Boolean,
)

interface SearchKindergartensUseCase {
    fun search(
        query: KindergartenSearchQuery,
        page: Int,
        size: Int,
    ): KindergartenSearchPage

    fun aggregate(
        query: KindergartenSearchQuery,
        zoomLevel: Int,
    ): KindergartenAggregation

    fun count(query: KindergartenSearchQuery): Int

    fun countTagged(tag: ServiceTag): Int

    fun countWithin(
        bounds: GeoArea,
        tags: List<ServiceTag>,
    ): Int
}
