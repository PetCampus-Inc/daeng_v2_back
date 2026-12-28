package com.petcampus.knockdog.domain.kindergarten.adapter.inbound.web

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
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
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

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql: MySQLContainer<*> = MySQLContainer("mysql:8.0")
    }
}
