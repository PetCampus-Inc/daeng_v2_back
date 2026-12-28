package com.petcampus.knockdog.domain.kindergarten.application.port.input

import com.petcampus.knockdog.domain.kindergarten.application.port.output.PlaceName
import com.petcampus.knockdog.domain.kindergarten.domain.GeoPoint
import com.petcampus.knockdog.domain.kindergarten.domain.RegionSuggestion
import com.petcampus.knockdog.domain.kindergarten.domain.ServiceTag

data class FilterSuggestion(
    val tag: ServiceTag,
    val count: Int,
)

data class SuggestedPlace(
    val place: PlaceName,
    val distanceKm: Double,
)

data class KindergartenSuggestions(
    val regions: List<RegionSuggestion>,
    val filters: List<FilterSuggestion>,
    val places: List<SuggestedPlace>,
)

data class NearbyKindergarten(
    val item: KindergartenDistance,
    val bookmarked: Boolean?,
)

interface SuggestKindergartensUseCase {
    fun autocomplete(
        query: String,
        origin: GeoPoint,
    ): KindergartenSuggestions

    fun nearby(
        naverPlaceId: String,
        origin: GeoPoint,
        userCode: String?,
    ): List<NearbyKindergarten>
}
