package com.petcampus.knockdog.domain.kindergarten.adapter.inbound.web

import com.petcampus.knockdog.domain.bookmark.application.port.output.SaveBookmarkPort
import com.petcampus.knockdog.domain.bookmark.domain.Bookmark
import com.petcampus.knockdog.domain.kindergarten.application.port.output.SaveKindergartenPort
import com.petcampus.knockdog.domain.kindergarten.domain.Kindergarten
import com.petcampus.knockdog.domain.kindergarten.domain.KindergartenBusinessHour
import com.petcampus.knockdog.domain.kindergarten.domain.KindergartenCategory
import com.petcampus.knockdog.domain.kindergarten.domain.KindergartenMenu
import com.petcampus.knockdog.domain.kindergarten.domain.KindergartenOption
import com.petcampus.knockdog.domain.kindergarten.domain.KindergartenOptionGroup
import com.petcampus.knockdog.domain.kindergarten.domain.KindergartenRegion
import org.hamcrest.Matchers.closeTo
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.containsInAnyOrder
import org.hamcrest.Matchers.hasToString
import org.hamcrest.Matchers.startsWith
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.transaction.annotation.Transactional
import org.testcontainers.containers.MySQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.LocalTime

@Testcontainers
@SpringBootTest
@ActiveProfiles("testcontainers")
@AutoConfigureMockMvc
@Transactional
class KindergartenMapEndpointTest {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var saveKindergartenPort: SaveKindergartenPort

    @Autowired
    private lateinit var saveBookmarkPort: SaveBookmarkPort

    private val origin = "37.5000,127.0000"
    private val bounds = "126.9,37.4,127.1,37.6"

    private fun save(
        id: String,
        name: String = "유치원$id",
        lat: Double? = 37.5,
        lng: Double? = 127.0,
        address: String = "서울특별시 강남구 테헤란로 1",
        categories: List<String> = listOf("KINDERGARTEN"),
        options: List<Pair<KindergartenOptionGroup, String>> = emptyList(),
        prices: List<Int> = emptyList(),
        hours: Pair<String, String>? = null,
        region: KindergartenRegion? = KindergartenRegion("강남구", "역삼동", "역삼1동"),
    ) = saveKindergartenPort.save(
        Kindergarten.seedFromCrawl(
            naverPlaceId = id,
            name = name,
            phoneNumber = "02-000-0000",
            address = address,
            addressDetail = null,
            lat = lat,
            lng = lng,
            thumbnailS3Key = "thumbnail/$id.webp",
            visitorReviewCount = 3,
            blogReviewCount = 2,
            categories = categories.map { KindergartenCategory(it) },
            businessHours =
                listOfNotNull(
                    hours?.let { (open, close) ->
                        KindergartenBusinessHour(
                            "DEFAULT",
                            LocalTime.parse(open),
                            LocalTime.parse(close),
                            LocalTime.parse(open),
                            LocalTime.parse(close),
                            emptyList(),
                        )
                    },
                ),
            links = emptyList(),
            options = options.map { KindergartenOption(it.first, it.second) },
            priceImages = emptyList(),
            menus =
                prices.mapIndexed { index, price ->
                    KindergartenMenu(
                        "COUNT_TICKET",
                        "DAYCARE",
                        "이용권",
                        null,
                        null,
                        null,
                        null,
                        price,
                        null,
                        false,
                        false,
                        null,
                        null,
                        index,
                    )
                },
            region = region,
        ),
    )

    private fun map(vararg params: Pair<String, String>): ResultActionsDsl =
        mockMvc.get("/api/v1/kindergartens/map") {
            param("refPoint", origin)
            param("zoomLevel", "14")
            params.forEach { param(it.first, it.second) }
        }

    private fun ResultActionsDsl.ids(vararg ids: String) =
        andExpect {
            status { isOk() }
            if (ids.isEmpty()) {
                jsonPath("$.data.schoolResult.list") { isEmpty() }
            } else {
                jsonPath("$.data.schoolResult.list[*].id", contains<String>(*ids))
            }
        }

    @Test
    fun `범위 안의 지도 노출 유치원만 가까운 순으로 페이지를 나눈다`() {
        save("near", lat = 37.501, prices = listOf(30000, 20000), hours = "09:00" to "19:00")
        save("far", lat = 37.55)
        save("middle", lat = 37.52)
        save("outside", lat = 37.9)
        save("hotel", categories = listOf("HOTEL"))
        save("nowhere", lat = null, lng = null)

        map("bounds" to bounds, "size" to "2").ids("near", "middle").andExpect {
            jsonPath("$.data.paging.totalPage") { value(2) }
            jsonPath("$.data.paging.hasNext") { value(true) }
            jsonPath("$.data.schoolResult.totalCount") { value(3) }
            jsonPath("$.data.schoolResult.list[0].price") { value(20000) }
            jsonPath("$.data.schoolResult.list[0].ctg") { value("KINDERGARTEN") }
            jsonPath("$.data.schoolResult.list[0].operationTimes.startTime") { value("09:00") }
            jsonPath("$.data.schoolResult.list[0].pickupType") { value("NONE") }
            jsonPath("$.data.schoolResult.list[0].serviceTags[*]", contains<String>("COUNT_TICKET"))
            jsonPath("$.data.schoolResult.list[0].businessStatus.isOpen") { doesNotExist() }
            jsonPath("$.data.schoolResult.nearbyCount") { value(0) }
            jsonPath("$.data.schoolResult.list[0].reviewCount") { value(0) }
            jsonPath("$.data.schoolResult.list[0].verified") { value(false) }
            jsonPath("$.data.schoolResult.list[0].attending") { value(false) }
            jsonPath("$.data.schoolResult.list[0].banner[0]") { value("thumbnail/near.webp") }
        }
        map("bounds" to bounds, "size" to "2", "page" to "2", "rank" to "REVIEW").ids("far")
        map("bounds" to bounds, "page" to "9").ids()
    }

    @Test
    fun `같은 묶음의 태그는 하나만, 다른 묶음은 모두 만족해야 한다`() {
        save("hotel", options = listOf(KindergartenOptionGroup.DOG_SERVICE to "HOTEL"))
        save(
            "daycare-parking",
            lat = 37.51,
            options =
                listOf(
                    KindergartenOptionGroup.DOG_SERVICE to "DAYCARE",
                    KindergartenOptionGroup.VISITOR_AMENITY to "PARKING",
                ),
        )
        save("ticket", lat = 37.52, prices = listOf(10000))

        map("filters" to "HOTEL,DAYCARE").ids("hotel", "daycare-parking")
        map("filters" to "HOTEL,DAYCARE,PARKING").ids("daycare-parking")
        map("filters" to "COUNT_TICKET").ids("ticket")
        map("filters" to "TRAINER").ids()
        map("filters" to "NOT_A_TAG").andExpect { status { isBadRequest() } }
    }

    @Test
    fun `영업시간 태그는 거른 뒤에 페이지를 나눈다`() {
        save("late", hours = "09:00" to "22:00")
        save("early-close", lat = 37.51, hours = "09:00" to "18:00")
        save("late2", lat = 37.52, hours = "10:00" to "21:00")

        map("filters" to "LATE_PICK_UP", "size" to "1", "page" to "2").ids("late2").andExpect {
            jsonPath("$.data.schoolResult.totalCount") { value(2) }
        }
    }

    @Test
    fun `이름이 완전히 같으면 그 유치원과 반경 2km 목록을 돌려준다`() {
        save("target", name = "똑독 유치원", lat = 37.55)
        save("neighbor", lat = 37.56)
        save("distant", lat = 37.59)

        map("query" to " 똑독 유치원 ").ids("neighbor").andExpect {
            jsonPath("$.data.schoolResult.exact.id") { value("target") }
            jsonPath("$.data.schoolResult.exactCount") { value(1) }
            jsonPath("$.data.schoolResult.nearbyCount") { value(1) }
            jsonPath("$.data.schoolResult.totalCount") { value(2) }
        }
    }

    @Test
    fun `초성 일치를 부분 일치보다 먼저 보여주고 와일드카드는 글자로 본다`() {
        save("chosung", name = "ab랜드", lat = 37.55)
        save("partial", name = "ＡＢ하우스", lat = 37.52)
        save("near", name = "똑독 놀이방", lat = 37.58)
        save("nearer", name = "뚜두 하우스", lat = 37.57)

        map("query" to "ab").ids("chosung", "partial")
        map("query" to "ㄸㄷ").ids("nearer", "near")
        map("query" to "%").ids()
        map("query" to "_").ids()
    }

    @Test
    fun `지역명 검색은 해당 지역만 돌려준다`() {
        save("yeoksam")
        save(
            "jamsil",
            address = "서울특별시 송파구 올림픽로 1",
            region = KindergartenRegion("송파구", "잠실동", "잠실본동"),
        )

        map("query" to "송파구").ids("jamsil")
        map("query" to "서울 역삼동").ids("yeoksam")
        map("query" to "부산 송파구").ids()
    }

    @Test
    fun `잘못된 좌표와 페이지 크기를 처리한다`() {
        save("one")

        map("bounds" to "1,2,3").andExpect { status { isBadRequest() } }
        map("bounds" to "a,b,c,d").andExpect { status { isBadRequest() } }
        mockMvc
            .get("/api/v1/kindergartens/map") { param("refPoint", "37.5") }
            .andExpect { status { isBadRequest() } }
        map("size" to "0").ids("one")
        map("size" to "100000").ids("one")
    }

    @Test
    fun `개수는 같은 조건의 목록 개수와 같고 refPoint가 없으면 범위만 센다`() {
        save("target", name = "똑독 유치원", lat = 37.55)
        save("neighbor", lat = 37.56)
        save("outside", lat = 37.9)

        mockMvc
            .get("/api/v1/kindergartens/count") { param("bounds", bounds) }
            .andExpect {
                status { isOk() }
                jsonPath("$.data.totalCount") { value(2) }
            }
        mockMvc
            .get("/api/v1/kindergartens/count") {
                param("refPoint", origin)
                param("query", "똑독 유치원")
            }.andExpect { jsonPath("$.data.totalCount") { value(2) } }
        mockMvc.get("/api/v1/kindergartens/count").andExpect { status { isBadRequest() } }
    }

    @Test
    fun `줌 수준에 따라 시도 또는 시군구로 집계하고 결과 범위를 돌려준다`() {
        save("a", lat = 37.50, lng = 127.00)
        save("b", lat = 37.52, lng = 127.04)

        fun aggregate(zoom: String) =
            mockMvc.get("/api/v1/kindergartens/map/aggregations") {
                param("refPoint", origin)
                param("zoomLevel", zoom)
            }

        aggregate("10").andExpect {
            status { isOk() }
            jsonPath("$.data.aggregations.sidoAggregations[0].code") { value("11") }
            jsonPath("$.data.aggregations.sidoAggregations[0].label") { value("서울특별시") }
            jsonPath("$.data.aggregations.sidoAggregations[0].count") { value(2) }
            jsonPath("$.data.aggregations.sidoAggregations[0].coord.lat") { value(37.5665) }
            jsonPath("$.data.aggregations.sidoAggregations[0].nextZoom") { value(12) }
            jsonPath("$.data.bounds.swLat") { value(37.50) }
            jsonPath("$.data.bounds.neLng") { value(127.04) }
        }
        aggregate("12").andExpect {
            jsonPath("$.data.aggregations.sigunAggregations[0].code") { value("11680") }
            jsonPath("$.data.aggregations.sigunAggregations[0].label") { value("강남구") }
            jsonPath("$.data.aggregations.sigunAggregations[0].coord.lng", closeTo(127.02, 1e-9))
            jsonPath("$.data.aggregations.sigunAggregations[0].nextZoom") { value(14) }
        }
        aggregate("14").andExpect {
            jsonPath("$.data.aggregations.sidoAggregations") { value(null as Any?) }
            jsonPath("$.data.aggregations.sigunAggregations") { value(null as Any?) }
        }
    }

    private fun nearby(
        id: String,
        userCode: String? = null,
    ) = mockMvc.get("/api/v1/kindergartens/$id/nearby") {
        param("lat", "37.5")
        param("lng", "127.0")
        userCode?.let { with(user(it)) }
    }

    @Test
    fun `근처 유치원은 3km 안에서 자신을 빼고 가까운 순으로 10개까지 돌려준다`() {
        save("base")
        (1..11).forEach { save("n$it", lat = 37.5 + it * 0.001) }
        save("far", lat = 37.6)
        save("hotel", categories = listOf("HOTEL"))

        nearby("base").andExpect {
            status { isOk() }
            jsonPath("$.data[*].id", contains<String>(*Array(10) { "n${it + 1}" }))
            jsonPath("$.data[0].dist", hasToString<Any>(startsWith("0.111")))
            jsonPath("$.data[0].bookmarked") { value(null as Any?) }
        }
        nearby("missing").andExpect { status { isNotFound() } }
    }

    @Test
    fun `로그인하면 북마크 여부를 채운다`() {
        save("base")
        save("marked", lat = 37.501)
        save("plain", lat = 37.502)
        saveBookmarkPort.createIfAbsent(Bookmark.create("usercode", "marked"))

        nearby("base", "usercode").andExpect {
            jsonPath("$.data[0].bookmarked") { value(true) }
            jsonPath("$.data[1].bookmarked") { value(false) }
        }
    }

    @Test
    fun `카드는 V1과 같은 값 표현과 저장 순서를 지킨다`() {
        saveKindergartenPort.save(
            Kindergarten.seedFromCrawl(
                naverPlaceId = "card",
                name = "카드",
                phoneNumber = null,
                address = "서울특별시 강남구 테헤란로 1",
                addressDetail = null,
                lat = 37.5,
                lng = 127.0,
                thumbnailS3Key = null,
                visitorReviewCount = 0,
                blogReviewCount = 0,
                categories = listOf("KINDERGARTEN", "HOTEL", "CAFE").map { KindergartenCategory(it) },
                businessHours =
                    listOf("ZETA" to "18:00", "ALPHA" to "00:00").map { (profile, close) ->
                        val open = LocalTime.MIDNIGHT
                        val end = LocalTime.parse(close)
                        KindergartenBusinessHour(profile, open, end, open, end, emptyList())
                    } +
                        KindergartenBusinessHour(
                            "DEFAULT",
                            LocalTime.of(9, 0),
                            LocalTime.MIDNIGHT,
                            LocalTime.of(9, 0),
                            LocalTime.MIDNIGHT,
                            emptyList(),
                        ),
                links = emptyList(),
                options = emptyList(),
                priceImages = emptyList(),
                menus =
                    listOf(0, 5000).mapIndexed { index, price ->
                        KindergartenMenu(
                            "COUNT_TICKET",
                            "DAYCARE",
                            "이용권",
                            null,
                            null,
                            null,
                            null,
                            price,
                            null,
                            false,
                            false,
                            null,
                            null,
                            index,
                        )
                    },
            ),
        )

        map().andExpect {
            jsonPath("$.data.schoolResult.list[0].ctg") { value("KINDERGARTEN,HOTEL,CAFE") }
            jsonPath("$.data.schoolResult.list[0].price") { value(5000) }
            jsonPath("$.data.schoolResult.list[0].phoneNumber") { value("") }
            jsonPath("$.data.schoolResult.list[0].operationTimes.endTime") { value("24:00") }
        }
    }

    private fun autocomplete(query: String) =
        mockMvc.get("/api/v1/kindergartens/autocomplete") {
            param("query", query)
            param("coord", origin)
        }

    @Test
    fun `자동완성은 단어 앞부분으로 유치원 이름과 필터를 제안한다`() {
        save("far", name = "행복 똑독", lat = 37.52)
        save("near", name = "똑독 유치원")
        save("hidden", name = "똑독 미용", categories = listOf("GROOMING"))
        save("middle", name = "우리똑독", options = listOf(KindergartenOptionGroup.VISITOR_AMENITY to "PARKING"))

        autocomplete("똑독").andExpect {
            status { isOk() }
            jsonPath("$.data.place[*].id", contains<String>("near", "far"))
            jsonPath("$.data.place[0].title") { value("똑독 유치원") }
            jsonPath("$.data.place[0].ctg") { value("KINDERGARTEN") }
            jsonPath("$.data.place[0].coord.lat") { value(37.5) }
            jsonPath("$.data.suggestion") { isEmpty() }
        }
        autocomplete("주차").andExpect {
            jsonPath("$.data.suggestion[0].type") { value("FILTER_ITEM") }
            jsonPath("$.data.suggestion[0].code") { value("PARKING") }
            jsonPath("$.data.suggestion[0].label") { value("주차장") }
            jsonPath("$.data.suggestion[0].count") { value(1) }
            jsonPath("$.data.suggestion[0].zoom") { value(7) }
        }
        autocomplete("수영").andExpect { jsonPath("$.data.suggestion") { isEmpty() } }
    }

    @Test
    fun `지역 제안의 개수는 지역 검색 결과와 같고 겹치는 구 이름에는 시도를 붙인다`() {
        save("a", region = KindergartenRegion("중구", "신당동", "신당동"))
        save("b", address = "부산광역시 중구 중앙대로 1", region = KindergartenRegion("중구", "중앙동", "중앙동"))
        save("c", region = KindergartenRegion("강남구", "역삼동", "역삼1동"))
        save("d", lat = 37.52, region = KindergartenRegion("강남구", "역삼동", "역삼1동"))

        autocomplete("중구").andExpect {
            jsonPath("$.data.suggestion[*].label", containsInAnyOrder<String>("서울 중구", "부산 중구"))
        }
        autocomplete("강남").andExpect {
            jsonPath("$.data.suggestion[0].label") { value("강남구") }
            jsonPath("$.data.suggestion[0].count") { value(2) }
            jsonPath("$.data.suggestion[0].zoom") { value(12) }
            jsonPath("$.data.suggestion[0].code") { value("00000") }
        }
        autocomplete("역삼").andExpect {
            jsonPath("$.data.suggestion[0].label") { value("강남구 역삼동") }
            jsonPath("$.data.suggestion[0].count") { value(2) }
            jsonPath("$.data.suggestion[0].zoom") { value(14) }
            jsonPath("$.data.suggestion[0].coord.lat", closeTo(37.51, 1e-9))
        }
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql: MySQLContainer<*> = MySQLContainer("mysql:8.0")
    }
}
