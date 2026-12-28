package com.petcampus.knockdog.domain.kindergarten.application.service

import com.petcampus.knockdog.domain.kindergarten.application.port.input.KindergartenAggregation
import com.petcampus.knockdog.domain.kindergarten.application.port.input.KindergartenDistance
import com.petcampus.knockdog.domain.kindergarten.application.port.input.KindergartenSearchPage
import com.petcampus.knockdog.domain.kindergarten.application.port.input.KindergartenSearchQuery
import com.petcampus.knockdog.domain.kindergarten.application.port.input.SearchKindergartensUseCase
import com.petcampus.knockdog.domain.kindergarten.application.port.output.AggregationLevel
import com.petcampus.knockdog.domain.kindergarten.application.port.output.KindergartenMatch
import com.petcampus.knockdog.domain.kindergarten.application.port.output.SearchCriteria
import com.petcampus.knockdog.domain.kindergarten.application.port.output.SearchKindergartensPort
import com.petcampus.knockdog.domain.kindergarten.application.port.output.SearchText
import com.petcampus.knockdog.domain.kindergarten.domain.AdministrativeRegions
import com.petcampus.knockdog.domain.kindergarten.domain.GeoArea
import com.petcampus.knockdog.domain.kindergarten.domain.GeoPoint
import com.petcampus.knockdog.domain.kindergarten.domain.KindergartenSearchKeys
import com.petcampus.knockdog.domain.kindergarten.domain.RegionQuery
import com.petcampus.knockdog.domain.kindergarten.domain.ServiceTag
import com.petcampus.knockdog.domain.kindergarten.domain.ServiceTagGroup
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.time.ZoneId

@Service
@Transactional(readOnly = true)
class SearchKindergartensService(
    private val searchKindergartensPort: SearchKindergartensPort,
) : SearchKindergartensUseCase {
    override fun search(
        query: KindergartenSearchQuery,
        page: Int,
        size: Int,
    ): KindergartenSearchPage {
        val safePage = page.coerceIn(1, MAX_PAGE)
        val safeSize = if (size <= 0) DEFAULT_SIZE else size.coerceAtMost(MAX_SIZE)
        val found = find(query)
        val matches = found.list.slice((safePage - 1) * safeSize, safeSize)
        val exactMatches = listOfNotNull(found.exact)
        val kindergartens =
            searchKindergartensPort
                .findByIds((exactMatches + matches).map { it.id })
                .associateBy { requireNotNull(it.id).value }

        fun withDistance(match: KindergartenMatch) = KindergartenDistance(kindergartens.getValue(match.id), match.distanceKm)

        return KindergartenSearchPage(
            exact = found.exact?.let(::withDistance),
            items = matches.map(::withDistance),
            listCount = found.list.count,
            page = safePage,
            size = safeSize,
            searched = !query.keyword.isNullOrBlank(),
        )
    }

    override fun aggregate(
        query: KindergartenSearchQuery,
        zoomLevel: Int,
    ): KindergartenAggregation {
        val level =
            when {
                zoomLevel <= SIDO_MAX_ZOOM -> AggregationLevel.SIDO
                zoomLevel <= SIGUNGU_MAX_ZOOM -> AggregationLevel.SIGUNGU
                else -> null
            }
        if (candidates(baseCriteria(query), query.origin, query.tags).count == 0) {
            return KindergartenAggregation(level, emptyList(), null, empty = true)
        }
        val found = find(query)
        val exact = found.exact
        val regions =
            level?.let {
                val criteria =
                    if (exact == null) {
                        found.list.criteria()
                    } else {
                        SearchCriteria(ids = found.list.ids() + exact.id)
                    }
                searchKindergartensPort.aggregate(criteria, it)
            }
        val bounds = exact?.let { GeoArea(it.point.lat, it.point.lng, it.point.lat, it.point.lng) } ?: found.list.bounds()
        return KindergartenAggregation(level, regions.orEmpty(), bounds, empty = false)
    }

    override fun count(query: KindergartenSearchQuery): Int = find(query).let { it.list.count + if (it.exact == null) 0 else 1 }

    override fun countTagged(tag: ServiceTag): Int = candidates(SearchCriteria(), GeoPoint(0.0, 0.0), listOf(tag)).count

    override fun countWithin(
        bounds: GeoArea,
        tags: List<ServiceTag>,
    ): Int = candidates(SearchCriteria(area = bounds), GeoPoint(bounds.swLat, bounds.swLng), tags).count

    private fun find(query: KindergartenSearchQuery): Found {
        val base = baseCriteria(query)
        val keyword = query.keyword?.takeIf { it.isNotBlank() }
        if (keyword == null) return Found(null, candidates(base, query.origin, query.tags))

        val normalized = KindergartenSearchKeys.normalize(keyword)
        val exact =
            candidates(base.copy(text = SearchText.ExactName(normalized)), query.origin, query.tags)
                .slice(0, 1)
                .firstOrNull()
        if (exact != null) {
            val around = SearchCriteria(area = GeoArea.around(exact.point, EXACT_RADIUS_KM), excludedId = exact.id)
            return Found(exact, candidates(around, exact.point, query.tags))
        }

        val region = RegionQuery.parse(keyword)?.takeIf { searchKindergartensPort.existsInRegion(it) }
        val text = region?.let { SearchText.Region(it) } ?: SearchText.Similar(normalized, KindergartenSearchKeys.chosung(keyword))
        return Found(null, candidates(base.copy(text = text), query.origin, query.tags))
    }

    private fun baseCriteria(query: KindergartenSearchQuery): SearchCriteria {
        val area =
            query.bounds
                ?: query.distanceKm.takeIf { it > 0 }?.let { GeoArea.around(query.origin, it.toDouble()) }
        val sidoCode =
            query.regionCode
                ?.takeIf { it.length >= 2 }
                ?.take(2)
                ?.takeIf { code -> code.all { it.isDigit() } && code != AdministrativeRegions.UNKNOWN_SIDO_CODE }
        return SearchCriteria(area = area, sidoCode = sidoCode)
    }

    private fun candidates(
        criteria: SearchCriteria,
        origin: GeoPoint,
        tags: List<ServiceTag>,
    ): Candidates {
        val (hoursTags, storedTags) = tags.partition { it.group == ServiceTagGroup.OPERATING_HOURS }
        val stored = criteria.copy(tags = storedTags)
        if (hoursTags.isEmpty()) return StoredCandidates(stored, origin)

        val matches = searchKindergartensPort.findMatches(stored, origin)
        val hours = searchKindergartensPort.findBusinessHours(matches.map { it.id })
        val now = LocalDateTime.now(ZONE)
        return FilteredCandidates(
            matches.filter { match -> hoursTags.any { it.matchesHours(hours[match.id].orEmpty(), now) } },
        )
    }

    private data class Found(
        val exact: KindergartenMatch?,
        val list: Candidates,
    )

    private interface Candidates {
        val count: Int

        fun slice(
            offset: Int,
            limit: Int,
        ): List<KindergartenMatch>

        fun ids(): List<Long>

        fun criteria(): SearchCriteria

        fun bounds(): GeoArea?
    }

    private inner class StoredCandidates(
        private val stored: SearchCriteria,
        private val origin: GeoPoint,
    ) : Candidates {
        private val summary by lazy { searchKindergartensPort.summarize(stored) }

        override val count: Int
            get() = summary.count

        override fun slice(
            offset: Int,
            limit: Int,
        ) = searchKindergartensPort.findMatches(stored, origin, offset, limit)

        override fun ids() = searchKindergartensPort.findMatches(stored, origin).map { it.id }

        override fun criteria() = stored

        override fun bounds() = summary.bounds
    }

    private class FilteredCandidates(
        private val matches: List<KindergartenMatch>,
    ) : Candidates {
        override val count: Int
            get() = matches.size

        override fun slice(
            offset: Int,
            limit: Int,
        ) = matches.drop(offset).take(limit)

        override fun ids() = matches.map { it.id }

        override fun criteria() = SearchCriteria(ids = ids())

        override fun bounds(): GeoArea? {
            if (matches.isEmpty()) return null
            val lats = matches.map { it.point.lat }
            val lngs = matches.map { it.point.lng }
            return GeoArea(lats.min(), lngs.min(), lats.max(), lngs.max())
        }
    }

    companion object {
        private val ZONE = ZoneId.of("Asia/Seoul")
        private const val DEFAULT_SIZE = 10
        private const val MAX_SIZE = 100
        private const val MAX_PAGE = 100_000
        private const val EXACT_RADIUS_KM = 2.0
        private const val SIDO_MAX_ZOOM = 10
        private const val SIGUNGU_MAX_ZOOM = 13
    }
}
