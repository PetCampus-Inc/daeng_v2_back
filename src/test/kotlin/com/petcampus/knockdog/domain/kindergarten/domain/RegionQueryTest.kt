package com.petcampus.knockdog.domain.kindergarten.domain

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RegionQueryTest {
    @Test
    fun `구, 동, 시도 접두를 해석한다`() {
        assertEquals(RegionQuery(null, "강남구", null), RegionQuery.parse("강남구"))
        assertEquals(RegionQuery("11", "강남구", null), RegionQuery.parse("서울 강남구"))
        assertEquals(RegionQuery(null, null, "청담동"), RegionQuery.parse(" 청담동 "))
        assertEquals(RegionQuery(null, "강남구", "청담동"), RegionQuery.parse("강남구 청담동"))
        assertEquals(RegionQuery(null, "성남시", "역삼1동"), RegionQuery.parse("성남시 역삼1동"))
    }

    @Test
    fun `지역 형태가 아니면 해석하지 않는다`() {
        assertNull(RegionQuery.parse("똑독"))
        assertNull(RegionQuery.parse("똑독 유치원"))
        assertNull(RegionQuery.parse(""))
    }
}
