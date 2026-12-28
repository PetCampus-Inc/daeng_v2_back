package com.petcampus.knockdog.domain.kindergarten.adapter.inbound.web

import com.petcampus.knockdog.domain.kindergarten.application.port.input.KindergartenAggregation
import com.petcampus.knockdog.domain.kindergarten.application.port.input.KindergartenDistance
import com.petcampus.knockdog.domain.kindergarten.application.port.input.KindergartenSearchPage
import com.petcampus.knockdog.domain.kindergarten.application.port.output.AggregationLevel
import com.petcampus.knockdog.domain.kindergarten.application.port.output.RegionCount
import com.petcampus.knockdog.domain.kindergarten.domain.AdministrativeRegions
import com.petcampus.knockdog.domain.kindergarten.domain.BusinessStatus
import com.petcampus.knockdog.domain.kindergarten.domain.GeoArea
import com.petcampus.knockdog.domain.kindergarten.domain.Kindergarten
import com.petcampus.knockdog.domain.kindergarten.domain.ServiceTag
import com.petcampus.knockdog.domain.kindergarten.domain.representative
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class PagingResponse(
    val currentPage: Int,
    val hasNext: Boolean,
    val totalPage: Int,
)

data class CoordinateResponse(
    val lat: Double,
    val lng: Double,
)

data class OperationTimesResponse(
    val startTime: String?,
    val endTime: String?,
) {
    companion object {
        private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")

        fun from(
            kindergarten: Kindergarten,
            now: LocalDateTime,
        ): OperationTimesResponse {
            val profile = kindergarten.businessHours.representative()
            val isWeekend = now.dayOfWeek == DayOfWeek.SATURDAY || now.dayOfWeek == DayOfWeek.SUNDAY
            val open = if (isWeekend) profile?.weekendOpen else profile?.weekdayOpen
            val close = if (isWeekend) profile?.weekendClose else profile?.weekdayClose
            if (open == null || close == null) return OperationTimesResponse(null, null)
            val end = if (close == LocalTime.MIDNIGHT) "24:00" else format(close)
            return OperationTimesResponse(format(open), end)
        }

        private fun format(time: LocalTime) = TIME_FORMAT.format(time)
    }
}

data class MapKindergartenResponse(
    val id: String,
    val title: String,
    val ctg: String,
    val operationTimes: OperationTimesResponse,
    val operationStatus: String,
    val businessStatus: BusinessStatus,
    val price: Int,
    val dist: Double,
    val roadAddress: String,
    val coords: CoordinateResponse,
    val reviewCount: Int,
    val rating: Double?,
    val verified: Boolean,
    val attending: Boolean,
    val serviceTags: List<ServiceTag>,
    val pickupType: String,
    val phoneNumber: String?,
    val banner: List<String>,
) {
    companion object {
        fun from(
            item: KindergartenDistance,
            now: LocalDateTime,
        ): MapKindergartenResponse {
            val kindergarten = item.kindergarten
            val status = BusinessStatus.of(kindergarten.businessHours, now)
            return MapKindergartenResponse(
                id = kindergarten.naverPlaceId,
                title = kindergarten.name,
                ctg = kindergarten.categories.joinToString(",") { it.value },
                operationTimes = OperationTimesResponse.from(kindergarten, now),
                operationStatus = if (status.opensNow()) "OPEN" else "CLOSED",
                businessStatus = status,
                price = kindergarten.lowestPrice,
                dist = item.distanceKm,
                roadAddress = kindergarten.address,
                coords = CoordinateResponse(requireNotNull(kindergarten.lat), requireNotNull(kindergarten.lng)),
                reviewCount = 0,
                rating = null,
                verified = false,
                attending = false,
                serviceTags = serviceTagsOf(kindergarten),
                pickupType = pickupTypeOf(kindergarten),
                phoneNumber = kindergarten.phoneNumber.orEmpty(),
                banner = KindergartenServiceTags.banner(kindergarten).distinct(),
            )
        }

        fun serviceTagsOf(kindergarten: Kindergarten): List<ServiceTag> =
            ServiceTag.displayed(kindergarten.options, kindergarten.menus.map { it.productType }.toSet())

        fun pickupTypeOf(kindergarten: Kindergarten): String {
            val codes = kindergarten.options.map { it.code }.toSet()
            return listOf("FREE_PICKUP", "PAID_PICKUP").firstOrNull { it in codes } ?: "NONE"
        }
    }
}

data class SchoolResultResponse(
    val totalCount: Int,
    val exactCount: Int,
    val nearbyCount: Int,
    val exact: MapKindergartenResponse?,
    val list: List<MapKindergartenResponse>,
)

data class KindergartenMapResponse(
    val paging: PagingResponse,
    val schoolResult: SchoolResultResponse,
) {
    companion object {
        fun from(
            page: KindergartenSearchPage,
            now: LocalDateTime,
        ) = KindergartenMapResponse(
            paging = PagingResponse(page.page, page.hasNext, page.totalPage),
            schoolResult =
                SchoolResultResponse(
                    totalCount = page.totalCount,
                    exactCount = page.exactCount,
                    nearbyCount = page.nearbyCount,
                    exact = page.exact?.let { MapKindergartenResponse.from(it, now) },
                    list = page.items.map { MapKindergartenResponse.from(it, now) },
                ),
        )
    }
}

data class KindergartenCountResponse(
    val totalCount: Int,
)

data class RegionAggregationResponse(
    val code: String,
    val label: String?,
    val count: Int,
    val coord: CoordinateResponse,
    val nextZoom: Int,
)

data class AggregationsResponse(
    val sidoAggregations: List<RegionAggregationResponse>?,
    val sigunAggregations: List<RegionAggregationResponse>?,
    val geoBoundAggregation: Any?,
)

data class BoundsResponse(
    val swLng: Double,
    val swLat: Double,
    val neLng: Double,
    val neLat: Double,
) {
    companion object {
        fun from(area: GeoArea) = BoundsResponse(area.swLng, area.swLat, area.neLng, area.neLat)
    }
}

data class KindergartenAggregationResponse(
    val aggregations: AggregationsResponse,
    val bounds: BoundsResponse?,
) {
    companion object {
        private const val SIDO_NEXT_ZOOM = 12
        private const val SIGUNGU_NEXT_ZOOM = 14

        fun from(aggregation: KindergartenAggregation): KindergartenAggregationResponse {
            val sido =
                when {
                    aggregation.empty -> emptyList()
                    aggregation.level == AggregationLevel.SIDO -> aggregation.regions.mapNotNull { sidoOf(it) }
                    else -> null
                }
            val sigungu =
                when {
                    aggregation.empty -> emptyList()
                    aggregation.level == AggregationLevel.SIGUNGU -> aggregation.regions.map { sigunguOf(it) }
                    else -> null
                }
            return KindergartenAggregationResponse(
                AggregationsResponse(sido, sigungu, null),
                aggregation.bounds?.let { BoundsResponse.from(it) },
            )
        }

        private fun sidoOf(region: RegionCount): RegionAggregationResponse? {
            val sido = AdministrativeRegions.sido(region.code) ?: return null
            val center = CoordinateResponse(sido.centerLat, sido.centerLng)
            return RegionAggregationResponse(sido.code, sido.fullName, region.count, center, SIDO_NEXT_ZOOM)
        }

        private fun sigunguOf(region: RegionCount) =
            RegionAggregationResponse(
                region.code,
                AdministrativeRegions.sigunguName(region.code),
                region.count,
                CoordinateResponse(region.center.lat, region.center.lng),
                SIGUNGU_NEXT_ZOOM,
            )
    }
}
