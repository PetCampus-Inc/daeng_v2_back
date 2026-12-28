package com.petcampus.knockdog.domain.kindergarten.adapter.outbound.persistence

import com.petcampus.knockdog.domain.kindergarten.application.port.output.AggregationLevel
import com.petcampus.knockdog.domain.kindergarten.application.port.output.KindergartenMatch
import com.petcampus.knockdog.domain.kindergarten.application.port.output.MatchSummary
import com.petcampus.knockdog.domain.kindergarten.application.port.output.PlaceName
import com.petcampus.knockdog.domain.kindergarten.application.port.output.RegionCount
import com.petcampus.knockdog.domain.kindergarten.application.port.output.SearchCriteria
import com.petcampus.knockdog.domain.kindergarten.application.port.output.SearchKindergartensPort
import com.petcampus.knockdog.domain.kindergarten.application.port.output.SearchText
import com.petcampus.knockdog.domain.kindergarten.domain.GeoArea
import com.petcampus.knockdog.domain.kindergarten.domain.GeoPoint
import com.petcampus.knockdog.domain.kindergarten.domain.Kindergarten
import com.petcampus.knockdog.domain.kindergarten.domain.KindergartenBusinessHour
import com.petcampus.knockdog.domain.kindergarten.domain.RegionGroup
import com.petcampus.knockdog.domain.kindergarten.domain.RegionQuery
import com.petcampus.knockdog.domain.kindergarten.domain.ServiceTag
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class KindergartenSearchAdapter(
    private val jdbcTemplate: NamedParameterJdbcTemplate,
    private val kindergartenJpaRepository: KindergartenJpaRepository,
    private val categoryJpaRepository: KindergartenCategoryJpaRepository,
    private val businessHourJpaRepository: KindergartenBusinessHourJpaRepository,
    private val optionJpaRepository: KindergartenOptionJpaRepository,
    private val priceImageJpaRepository: KindergartenPriceImageJpaRepository,
    private val menuJpaRepository: KindergartenMenuJpaRepository,
) : SearchKindergartensPort {
    @Transactional(readOnly = true)
    override fun findByNamePrefix(prefix: String): List<PlaceName> {
        val where = Where(SearchCriteria())
        where.parameters
            .addValue("namePrefix", "${escape(prefix)}%")
            .addValue("wordPrefix", "% ${escape(prefix)}%")
        val sql =
            "SELECT k.id, k.naver_place_id, k.name, k.address, k.lat, k.lng FROM kindergartens k WHERE ${where.sql} " +
                "AND (k.name COLLATE utf8mb4_bin LIKE :namePrefix OR k.name COLLATE utf8mb4_bin LIKE :wordPrefix) ORDER BY k.id"
        val rows =
            jdbcTemplate.query(sql, where.parameters) { row, _ ->
                row.getLong("id") to
                    PlaceName(
                        id = row.getString("naver_place_id"),
                        name = row.getString("name"),
                        address = row.getString("address"),
                        categories = emptyList(),
                        point = GeoPoint(row.getDouble("lat"), row.getDouble("lng")),
                    )
            }
        if (rows.isEmpty()) return emptyList()
        val categories =
            categoryJpaRepository
                .findAllByKindergartenIdIn(
                    rows.map { it.first },
                ).sortedBy { it.id }
                .groupBy { it.kindergartenId }
        return rows.map { (id, place) -> place.copy(categories = categories[id].orEmpty().map { it.category }) }
    }

    override fun findRegionGroups(): List<RegionGroup> {
        val where = Where(SearchCriteria())
        val sql =
            "SELECT k.sido_code, k.sigungu, k.legal_dong, k.admin_dong, COUNT(*) AS total, " +
                "SUM(k.lat) AS lat_sum, SUM(k.lng) AS lng_sum FROM kindergartens k " +
                "WHERE ${where.sql} AND k.sigungu IS NOT NULL AND k.legal_dong IS NOT NULL " +
                "GROUP BY k.sido_code, k.sigungu, k.legal_dong, k.admin_dong " +
                "ORDER BY k.sido_code, k.sigungu, k.legal_dong, k.admin_dong"
        return jdbcTemplate.query(sql, where.parameters) { row, _ ->
            RegionGroup(
                sidoCode = row.getString("sido_code"),
                sigungu = row.getString("sigungu"),
                legalDong = row.getString("legal_dong"),
                adminDong = row.getString("admin_dong"),
                count = row.getInt("total"),
                latSum = row.getDouble("lat_sum"),
                lngSum = row.getDouble("lng_sum"),
            )
        }
    }

    override fun findMatches(
        criteria: SearchCriteria,
        origin: GeoPoint,
        offset: Int,
        limit: Int?,
    ): List<KindergartenMatch> {
        if (criteria.ids?.isEmpty() == true) return emptyList()
        val where = Where(criteria)
        where.parameters
            .addValue("originLat", origin.lat)
            .addValue("originLng", origin.lng)
        val similar = criteria.text as? SearchText.Similar
        val textRank = if (similar == null) "" else "CASE WHEN k.name_chosung LIKE :chosung THEN 0 ELSE 1 END, "
        val page =
            if (limit == null) {
                ""
            } else {
                where.parameters.addValue("limit", limit).addValue("offset", offset)
                " LIMIT :limit OFFSET :offset"
            }
        val sql =
            "SELECT k.id, k.lat, k.lng, $DISTANCE AS distance_km FROM kindergartens k WHERE ${where.sql} " +
                "ORDER BY ${textRank}distance_km, k.id$page"
        return jdbcTemplate.query(sql, where.parameters) { row, _ ->
            KindergartenMatch(
                id = row.getLong("id"),
                point = GeoPoint(row.getDouble("lat"), row.getDouble("lng")),
                distanceKm = row.getDouble("distance_km"),
            )
        }
    }

    override fun summarize(criteria: SearchCriteria): MatchSummary {
        if (criteria.ids?.isEmpty() == true) return MatchSummary(0, null)
        val where = Where(criteria)
        val sql =
            "SELECT COUNT(*) AS total, MIN(k.lat) AS sw_lat, MIN(k.lng) AS sw_lng, MAX(k.lat) AS ne_lat, MAX(k.lng) AS ne_lng " +
                "FROM kindergartens k WHERE ${where.sql}"
        return jdbcTemplate
            .query(sql, where.parameters) { row, _ ->
                val count = row.getInt("total")
                val bounds =
                    if (count == 0) {
                        null
                    } else {
                        GeoArea(row.getDouble("sw_lat"), row.getDouble("sw_lng"), row.getDouble("ne_lat"), row.getDouble("ne_lng"))
                    }
                MatchSummary(count, bounds)
            }.single()
    }

    override fun aggregate(
        criteria: SearchCriteria,
        level: AggregationLevel,
    ): List<RegionCount> {
        if (criteria.ids?.isEmpty() == true) return emptyList()
        val where = Where(criteria)
        val column =
            when (level) {
                AggregationLevel.SIDO -> "k.sido_code"
                AggregationLevel.SIGUNGU -> "k.sigungu_code"
            }
        val sql =
            "SELECT $column AS code, COUNT(*) AS total, AVG(k.lat) AS lat, AVG(k.lng) AS lng " +
                "FROM kindergartens k WHERE ${where.sql} GROUP BY $column ORDER BY $column"
        return jdbcTemplate.query(sql, where.parameters) { row, _ ->
            RegionCount(row.getString("code"), row.getInt("total"), GeoPoint(row.getDouble("lat"), row.getDouble("lng")))
        }
    }

    override fun existsInRegion(query: RegionQuery): Boolean {
        val parameters = MapSqlParameterSource()
        val region = regionCondition(query, parameters)
        val sql = "SELECT EXISTS(SELECT 1 FROM kindergartens k WHERE k.deleted_at IS NULL AND k.status = 'ACTIVE' AND $region)"
        return jdbcTemplate.queryForObject(sql, parameters, Boolean::class.java) == true
    }

    @Transactional(readOnly = true)
    override fun findByIds(ids: List<Long>): List<Kindergarten> {
        if (ids.isEmpty()) return emptyList()
        val entities = kindergartenJpaRepository.findAllById(ids).associateBy { requireNotNull(it.id) }
        val categories = categoryJpaRepository.findAllByKindergartenIdIn(ids).sortedBy { it.id }.groupBy { it.kindergartenId }
        val businessHours = businessHourJpaRepository.findAllByKindergartenIdIn(ids).sortedBy { it.id }.groupBy { it.kindergartenId }
        val options = optionJpaRepository.findAllByKindergartenIdIn(ids).sortedBy { it.id }.groupBy { it.kindergartenId }
        val priceImages = priceImageJpaRepository.findAllByKindergartenIdIn(ids).groupBy { it.kindergartenId }
        val menus = menuJpaRepository.findAllByKindergartenIdIn(ids).groupBy { it.kindergartenId }
        return ids.mapNotNull { id ->
            entities[id]?.toDomain(
                categories = categories[id].orEmpty(),
                businessHours = businessHours[id].orEmpty(),
                links = emptyList(),
                options = options[id].orEmpty(),
                priceImages = priceImages[id].orEmpty().sortedBy { it.displayOrder },
                menus = menus[id].orEmpty().sortedBy { it.displayOrder },
            )
        }
    }

    @Transactional(readOnly = true)
    override fun findBusinessHours(ids: List<Long>): Map<Long, List<KindergartenBusinessHour>> =
        if (ids.isEmpty()) {
            emptyMap()
        } else {
            businessHourJpaRepository.findAllByKindergartenIdIn(ids).sortedBy { it.id }.groupBy({ it.kindergartenId }, { it.toDomain() })
        }

    private fun regionCondition(
        query: RegionQuery,
        parameters: MapSqlParameterSource,
    ): String {
        val conditions = mutableListOf<String>()
        query.sidoCode?.let {
            parameters.addValue("regionSido", it)
            conditions += "k.sido_code = :regionSido"
        }
        val district = query.district
        val dong = query.dong
        district?.let {
            parameters.addValue("district", it).addValue("districtSuffix", "% ${escape(it)}")
        }
        dong?.let { parameters.addValue("dong", it) }
        val inDistrict = "(k.sigungu = :district OR k.sigungu LIKE :districtSuffix)"
        val inDong = "(k.legal_dong = :dong OR k.admin_dong = :dong)"
        val token = district ?: requireNotNull(dong)
        val stored =
            when {
                district != null && dong != null -> "$inDistrict AND $inDong"
                district != null -> {
                    parameters.addValue("dong", district)
                    "($inDistrict OR $inDong)"
                }
                else -> inDong
            }
        parameters.addValue("addressToken", "% ${escape(dong ?: token)} %")
        conditions += "(k.legal_dong IS NOT NULL AND $stored OR k.legal_dong IS NULL AND CONCAT(' ', k.address, ' ') LIKE :addressToken)"
        return conditions.joinToString(" AND ", "(", ")")
    }

    private inner class Where(
        criteria: SearchCriteria,
    ) {
        val parameters = MapSqlParameterSource()
        val sql: String

        init {
            val conditions =
                mutableListOf(
                    "k.shown_on_map = TRUE",
                    "k.status = 'ACTIVE'",
                    "k.deleted_at IS NULL",
                    "k.lat IS NOT NULL",
                    "k.lng IS NOT NULL",
                )
            criteria.area?.let {
                parameters
                    .addValue("swLat", it.swLat)
                    .addValue("neLat", it.neLat)
                    .addValue("swLng", it.swLng)
                    .addValue("neLng", it.neLng)
                conditions += "k.lat BETWEEN :swLat AND :neLat AND k.lng BETWEEN :swLng AND :neLng"
            }
            criteria.sidoCode?.let {
                parameters.addValue("sidoCode", it)
                conditions += "k.sido_code = :sidoCode"
            }
            criteria.ids?.let {
                parameters.addValue("ids", it)
                conditions += "k.id IN (:ids)"
            }
            criteria.excludedId?.let {
                parameters.addValue("excludedId", it)
                conditions += "k.id <> :excludedId"
            }
            criteria.tags
                .distinct()
                .groupBy { it.group ?: it }
                .values
                .forEach { tags -> conditions += tags.joinToString(" OR ", "(", ")") { tagCondition(it) } }
            criteria.text?.let { conditions += textCondition(it) }
            sql = conditions.joinToString(" AND ")
        }

        private fun tagCondition(tag: ServiceTag): String {
            val name = tag.name
            return when {
                tag.optionGroup != null -> {
                    parameters.addValue("${name}Group", tag.optionGroup.name).addValue("${name}Codes", tag.optionCodes)
                    "EXISTS (SELECT 1 FROM kindergarten_options o WHERE o.kindergarten_id = k.id " +
                        "AND o.deleted_at IS NULL AND o.option_group = :${name}Group AND o.option_code IN (:${name}Codes))"
                }
                tag.productType != null -> {
                    parameters.addValue("${name}Product", tag.productType)
                    "EXISTS (SELECT 1 FROM kindergarten_menus m WHERE m.kindergarten_id = k.id " +
                        "AND m.deleted_at IS NULL AND m.product_type = :${name}Product)"
                }
                else -> "FALSE"
            }
        }

        private fun textCondition(text: SearchText): String =
            when (text) {
                is SearchText.ExactName -> {
                    parameters.addValue("exactName", text.normalized)
                    "k.name_normalized = :exactName"
                }
                is SearchText.Region -> regionCondition(text.query, parameters)
                is SearchText.Similar -> {
                    parameters
                        .addValue("chosung", "%${escape(text.chosung)}%")
                        .addValue("partialName", "%${escape(text.normalized)}%")
                    "(k.name_chosung LIKE :chosung OR k.name_normalized LIKE :partialName)"
                }
            }
    }

    private fun escape(value: String): String = value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

    companion object {
        private const val DISTANCE =
            "2 * 6371.0 * ASIN(SQRT(LEAST(1, POW(SIN(RADIANS(k.lat - :originLat) / 2), 2) + " +
                "COS(RADIANS(:originLat)) * COS(RADIANS(k.lat)) * POW(SIN(RADIANS(k.lng - :originLng) / 2), 2))))"
    }
}
