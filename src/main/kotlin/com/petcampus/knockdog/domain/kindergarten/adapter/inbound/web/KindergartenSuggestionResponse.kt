package com.petcampus.knockdog.domain.kindergarten.adapter.inbound.web

import com.petcampus.knockdog.domain.kindergarten.application.port.input.KindergartenSuggestions
import com.petcampus.knockdog.domain.kindergarten.application.port.input.NearbyKindergarten
import com.petcampus.knockdog.domain.kindergarten.domain.BusinessStatus
import com.petcampus.knockdog.domain.kindergarten.domain.ServiceTag
import java.time.LocalDateTime

data class NearbyKindergartenResponse(
    val id: String,
    val title: String,
    val ctg: String,
    val roadAddress: String,
    val dist: Double,
    val operationTimes: OperationTimesResponse,
    val operationStatus: String,
    val businessStatus: BusinessStatus,
    val serviceTags: List<ServiceTag>,
    val pickupType: String,
    val price: Int,
    val reviewCount: Int,
    val rating: Double?,
    val verified: Boolean,
    val memoDate: String?,
    val banner: List<String>,
    val phoneNumber: String?,
    val bookmarked: Boolean?,
) {
    companion object {
        fun from(
            nearby: NearbyKindergarten,
            now: LocalDateTime,
        ): NearbyKindergartenResponse {
            val card = MapKindergartenResponse.from(nearby.item, now)
            return NearbyKindergartenResponse(
                card.id,
                card.title,
                card.ctg,
                card.roadAddress,
                card.dist,
                card.operationTimes,
                card.operationStatus,
                card.businessStatus,
                card.serviceTags,
                card.pickupType,
                card.price,
                card.reviewCount,
                card.rating,
                card.verified,
                null,
                card.banner,
                card.phoneNumber,
                nearby.bookmarked,
            )
        }
    }
}

data class SuggestionResponse(
    val type: String,
    val code: String,
    val label: String,
    val coord: CoordinateResponse?,
    val count: Int,
    val zoom: Int,
)

data class SuggestedPlaceResponse(
    val id: String,
    val title: String,
    val coord: CoordinateResponse,
    val dist: Double,
    val ctg: String,
    val roadAddress: String,
)

data class AutocompleteResponse(
    val suggestion: List<SuggestionResponse>,
    val place: List<SuggestedPlaceResponse>,
) {
    companion object {
        private const val UNKNOWN_REGION_CODE = "00000"
        private const val FILTER_ZOOM = 7

        fun from(suggestions: KindergartenSuggestions) =
            AutocompleteResponse(
                suggestion =
                    suggestions.regions.map {
                        val coord = CoordinateResponse(it.center.lat, it.center.lng)
                        SuggestionResponse("REGION", UNKNOWN_REGION_CODE, it.label, coord, it.count, it.zoom)
                    } +
                        suggestions.filters.map {
                            SuggestionResponse("FILTER_ITEM", it.tag.name, it.tag.label, null, it.count, FILTER_ZOOM)
                        },
                place =
                    suggestions.places.map {
                        SuggestedPlaceResponse(
                            id = it.place.id,
                            title = it.place.name,
                            coord = CoordinateResponse(it.place.point.lat, it.place.point.lng),
                            dist = it.distanceKm,
                            ctg = it.place.categories.joinToString(","),
                            roadAddress = it.place.address,
                        )
                    },
            )
    }
}
