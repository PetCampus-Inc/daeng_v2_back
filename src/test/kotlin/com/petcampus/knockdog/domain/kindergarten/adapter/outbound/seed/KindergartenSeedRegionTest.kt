package com.petcampus.knockdog.domain.kindergarten.adapter.outbound.seed

import com.petcampus.knockdog.domain.kindergarten.domain.KindergartenRegion
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KindergartenSeedRegionTest {
    private fun crawled(
        roadAddress: String,
        address: String?,
    ) = CrawledKindergarten(id = 1, name = "똑독", roadAddress = roadAddress, address = address)

    @Test
    fun `시도가 빠진 도로명주소는 지번주소의 시도와 시군구를 붙인다`() {
        val kindergarten =
            KindergartenSeedConverter.toDomain(crawled("가락로37길 3 2층", "서울특별시 송파구 송파동 1"), emptyList())

        assertEquals("서울특별시 송파구 가락로37길 3 2층", kindergarten.address)
    }

    @Test
    fun `시와 구가 함께 있으면 둘 다 붙이고 온전한 주소는 그대로 둔다`() {
        val stripped =
            KindergartenSeedConverter.toDomain(crawled("정자일로 1", "경기도 성남시 분당구 정자동 1"), emptyList())
        val full =
            KindergartenSeedConverter.toDomain(crawled("서울특별시 중구 동호로 1", "서울특별시 중구 신당동 1"), emptyList())

        assertEquals("경기도 성남시 분당구 정자일로 1", stripped.address)
        assertEquals("서울특별시 중구 동호로 1", full.address)
    }

    @Test
    fun `지역 정보가 있으면 채우고 없으면 비운다`() {
        val region = KindergartenRegion("송파구", "송파동", "송파1동")

        val withRegion = KindergartenSeedConverter.toDomain(crawled("서울특별시 송파구 가락로 1", null), emptyList(), region)
        val withoutRegion = KindergartenSeedConverter.toDomain(crawled("서울특별시 송파구 가락로 1", null), emptyList())

        assertEquals(region, withRegion.region)
        assertNull(withoutRegion.region)
    }

    @Test
    fun `중복된 영업시간 이름, 카테고리, 링크, 옵션, 가격표 이미지는 첫 항목만 남긴다`() {
        val duplicated =
            crawled("서울특별시 송파구 가락로 1", null).copy(
                categories = listOf("KINDERGARTEN", "KINDERGARTEN"),
                links = List(2) { CrawledLink("ETC", "https://example.com") },
                dogServices = listOf("HOTEL", "HOTEL"),
                menuImageS3Keys = listOf("menu/a.webp", "menu/a.webp"),
                businessHours =
                    listOf(
                        CrawledBusinessHour("DEFAULT", CrawledTimeRange("09:00", "18:00")),
                        CrawledBusinessHour("DEFAULT", CrawledTimeRange("10:00", "17:00")),
                    ),
            )

        val kindergarten = KindergartenSeedConverter.toDomain(duplicated, emptyList())

        assertEquals(1, kindergarten.categories.size)
        assertEquals(1, kindergarten.links.size)
        assertEquals(1, kindergarten.options.size)
        assertEquals(1, kindergarten.priceImages.size)
        assertEquals(
            "09:00",
            kindergarten.businessHours
                .single()
                .weekdayOpen
                .toString(),
        )
    }
}
