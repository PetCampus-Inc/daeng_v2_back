package com.petcampus.knockdog.domain.kindergarten.application.service

import com.petcampus.knockdog.domain.kindergarten.application.port.input.FilterSuggestion
import com.petcampus.knockdog.domain.kindergarten.application.port.input.GetKindergartenUseCase
import com.petcampus.knockdog.domain.kindergarten.application.port.input.KindergartenDistance
import com.petcampus.knockdog.domain.kindergarten.application.port.input.KindergartenSuggestions
import com.petcampus.knockdog.domain.kindergarten.application.port.input.NearbyKindergarten
import com.petcampus.knockdog.domain.kindergarten.application.port.input.SearchKindergartensUseCase
import com.petcampus.knockdog.domain.kindergarten.application.port.input.SuggestKindergartensUseCase
import com.petcampus.knockdog.domain.kindergarten.application.port.input.SuggestedPlace
import com.petcampus.knockdog.domain.kindergarten.application.port.output.LoadBookmarkedKindergartensPort
import com.petcampus.knockdog.domain.kindergarten.application.port.output.SearchCriteria
import com.petcampus.knockdog.domain.kindergarten.application.port.output.SearchKindergartensPort
import com.petcampus.knockdog.domain.kindergarten.domain.GeoArea
import com.petcampus.knockdog.domain.kindergarten.domain.GeoPoint
import com.petcampus.knockdog.domain.kindergarten.domain.RegionSuggestion
import com.petcampus.knockdog.domain.kindergarten.domain.ServiceTag
import com.petcampus.knockdog.global.exception.BusinessException
import com.petcampus.knockdog.global.exception.CommonErrorCode
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class SuggestKindergartensService(
    private val searchKindergartensPort: SearchKindergartensPort,
    private val searchKindergartensUseCase: SearchKindergartensUseCase,
    private val getKindergartenUseCase: GetKindergartenUseCase,
    private val loadBookmarkedKindergartensPort: LoadBookmarkedKindergartensPort,
) : SuggestKindergartensUseCase {
    override fun autocomplete(
        query: String,
        origin: GeoPoint,
    ): KindergartenSuggestions {
        val keyword = query.trim()
        if (keyword.isEmpty()) return KindergartenSuggestions(emptyList(), emptyList(), emptyList())
        val firstWord = keyword.split(WHITESPACE).first()

        val regions = RegionSuggestion.from(searchKindergartensPort.findRegionGroups()).filter { it.matches(keyword) }
        val filters =
            ServiceTag.entries
                .filter { tag -> tag.group != null && tag.label.split(WHITESPACE).any { it.startsWith(firstWord) } }
                .map { FilterSuggestion(it, searchKindergartensUseCase.countTagged(it)) }
                .filter { it.count > 0 }
        val places =
            searchKindergartensPort
                .findByNamePrefix(firstWord)
                .map { SuggestedPlace(it, origin.distanceKmTo(it.point)) }
                .sortedBy { it.distanceKm }
        return KindergartenSuggestions(regions, filters, places)
    }

    override fun nearby(
        naverPlaceId: String,
        origin: GeoPoint,
        userCode: String?,
    ): List<NearbyKindergarten> {
        val base = getKindergartenUseCase.getByNaverPlaceId(naverPlaceId)
        val lat = base.lat
        val lng = base.lng
        if (lat == null || lng == null) throw BusinessException(CommonErrorCode.RESOURCE_NOT_FOUND)
        val center = GeoPoint(lat, lng)
        val criteria = SearchCriteria(area = GeoArea.around(center, NEARBY_RADIUS_KM), excludedId = base.id?.value)
        val matches =
            searchKindergartensPort
                .findMatches(criteria, center, limit = NEARBY_LIMIT)
                .filter { it.distanceKm <= NEARBY_RADIUS_KM }
        val kindergartens = searchKindergartensPort.findByIds(matches.map { it.id })
        val bookmarkedIds = userCode?.let { loadBookmarkedKindergartensPort.findBookmarkedIds(it) }
        return kindergartens.map {
            val distance = origin.distanceKmTo(GeoPoint(requireNotNull(it.lat), requireNotNull(it.lng)))
            NearbyKindergarten(KindergartenDistance(it, distance), bookmarkedIds?.contains(it.naverPlaceId))
        }
    }

    companion object {
        private val WHITESPACE = Regex("\\s+")
        private const val NEARBY_RADIUS_KM = 3.0
        private const val NEARBY_LIMIT = 10
    }
}
