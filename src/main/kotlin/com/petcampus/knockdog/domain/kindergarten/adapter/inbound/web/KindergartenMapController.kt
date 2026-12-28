package com.petcampus.knockdog.domain.kindergarten.adapter.inbound.web

import com.petcampus.knockdog.domain.kindergarten.application.port.input.KindergartenSearchQuery
import com.petcampus.knockdog.domain.kindergarten.application.port.input.SearchKindergartensUseCase
import com.petcampus.knockdog.domain.kindergarten.domain.GeoArea
import com.petcampus.knockdog.domain.kindergarten.domain.GeoPoint
import com.petcampus.knockdog.domain.kindergarten.domain.ServiceTag
import com.petcampus.knockdog.global.response.Response
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDateTime
import java.time.ZoneId

enum class KindergartenRank { DISTANCE, REVIEW }

@RestController
@RequestMapping("/api/v1/kindergartens")
class KindergartenMapController(
    private val searchKindergartensUseCase: SearchKindergartensUseCase,
) {
    @GetMapping("/map")
    fun search(
        @RequestParam refPoint: String,
        @RequestParam(required = false) bounds: String?,
        @RequestParam(defaultValue = "0") distance: Int,
        @RequestParam(required = false) query: String?,
        @RequestParam(required = false) filters: List<ServiceTag>?,
        @RequestParam(required = false) region: String?,
        @RequestParam(defaultValue = "1") page: Int,
        @RequestParam(defaultValue = "10") size: Int,
        @RequestParam(required = false) rank: KindergartenRank?,
    ): Response<KindergartenMapResponse> {
        val searchQuery = searchQuery(refPoint, bounds, distance, query, filters, region)
        val result = searchKindergartensUseCase.search(searchQuery, page, size)
        return Response.success(KindergartenMapResponse.from(result, LocalDateTime.now(ZONE)))
    }

    @GetMapping("/map/aggregations")
    fun aggregate(
        @RequestParam refPoint: String,
        @RequestParam(required = false) bounds: String?,
        @RequestParam(defaultValue = "0") distance: Int,
        @RequestParam(defaultValue = "0") zoomLevel: Int,
        @RequestParam(required = false) query: String?,
        @RequestParam(required = false) filters: List<ServiceTag>?,
        @RequestParam(required = false) region: String?,
    ): Response<KindergartenAggregationResponse> {
        val searchQuery = searchQuery(refPoint, bounds, distance, query, filters, region)
        val result = searchKindergartensUseCase.aggregate(searchQuery, zoomLevel)
        return Response.success(KindergartenAggregationResponse.from(result))
    }

    @GetMapping("/count")
    fun count(
        @RequestParam(required = false) refPoint: String?,
        @RequestParam(required = false) bounds: String?,
        @RequestParam(defaultValue = "0") distance: Int,
        @RequestParam(required = false) query: String?,
        @RequestParam(required = false) filters: List<ServiceTag>?,
        @RequestParam(required = false) region: String?,
    ): Response<KindergartenCountResponse> {
        val total =
            if (refPoint.isNullOrBlank()) {
                val area = requireNotNull(parseArea(bounds)) { "bounds 또는 refPoint가 필요합니다." }
                searchKindergartensUseCase.countWithin(area, filters.orEmpty())
            } else {
                searchKindergartensUseCase.count(searchQuery(refPoint, bounds, distance, query, filters, region))
            }
        return Response.success(KindergartenCountResponse(total))
    }

    private fun searchQuery(
        refPoint: String,
        bounds: String?,
        distance: Int,
        query: String?,
        filters: List<ServiceTag>?,
        region: String?,
    ): KindergartenSearchQuery {
        val (lat, lng) = parseNumbers(refPoint, 2, "refPoint")
        return KindergartenSearchQuery(GeoPoint(lat, lng), parseArea(bounds), distance, query, filters.orEmpty(), region)
    }

    private fun parseArea(bounds: String?): GeoArea? {
        if (bounds.isNullOrBlank()) return null
        val (swLng, swLat, neLng, neLat) = parseNumbers(bounds, 4, "bounds")
        return GeoArea(swLat, swLng, neLat, neLng)
    }

    private fun parseNumbers(
        value: String,
        count: Int,
        name: String,
    ): List<Double> {
        val numbers = value.split(",").map { it.trim().toDoubleOrNull() }
        require(numbers.size == count && numbers.all { it != null && it.isFinite() }) { "$name 형식이 올바르지 않습니다." }
        return numbers.filterNotNull()
    }

    companion object {
        private val ZONE = ZoneId.of("Asia/Seoul")
    }
}
