package com.petcampus.knockdog.domain.kindergarten.adapter.inbound.web

import com.petcampus.knockdog.domain.kindergarten.application.port.input.SuggestKindergartensUseCase
import com.petcampus.knockdog.domain.kindergarten.domain.GeoPoint
import com.petcampus.knockdog.global.response.Response
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.security.Principal
import java.time.LocalDateTime
import java.time.ZoneId

@RestController
@RequestMapping("/api/v1/kindergartens")
class KindergartenSuggestionController(
    private val suggestKindergartensUseCase: SuggestKindergartensUseCase,
) {
    @GetMapping("/autocomplete")
    fun autocomplete(
        @RequestParam query: String,
        @RequestParam coord: String,
    ): Response<AutocompleteResponse> {
        val numbers = coord.split(",").mapNotNull { it.trim().toDoubleOrNull() }
        require(numbers.size == 2 && numbers.all { it.isFinite() }) { "coord 형식이 올바르지 않습니다." }
        val suggestions = suggestKindergartensUseCase.autocomplete(query, GeoPoint(numbers[0], numbers[1]))
        return Response.success(AutocompleteResponse.from(suggestions))
    }

    @GetMapping("/{id}/nearby")
    fun nearby(
        @PathVariable id: String,
        @RequestParam lat: Double,
        @RequestParam lng: Double,
        principal: Principal?,
    ): Response<List<NearbyKindergartenResponse>> {
        val nearby = suggestKindergartensUseCase.nearby(id, GeoPoint(lat, lng), principal?.name)
        val now = LocalDateTime.now(ZoneId.of("Asia/Seoul"))
        return Response.success(nearby.map { NearbyKindergartenResponse.from(it, now) })
    }
}
