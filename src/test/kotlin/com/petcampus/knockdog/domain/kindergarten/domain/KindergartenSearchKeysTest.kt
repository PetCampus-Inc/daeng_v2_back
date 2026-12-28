package com.petcampus.knockdog.domain.kindergarten.domain

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KindergartenSearchKeysTest {
    @Test
    fun `초성은 음절을 초성으로 바꾸고 공백을 없앤다`() {
        assertEquals("ㄸㄷㅇㅊㅇ", KindergartenSearchKeys.chosung("똑독 유치원"))
        assertEquals("Aㅂ2ㅎ", KindergartenSearchKeys.chosung("A방 2호"))
    }

    @Test
    fun `이름은 NFKC 정규화 후 소문자로 비교한다`() {
        assertEquals("abc", KindergartenSearchKeys.normalize("  ＡBC  "))
    }

    @Test
    fun `주소에서 시도와 시군구 코드를 뽑는다`() {
        assertEquals("11", AdministrativeRegions.sidoCode("서울특별시 강남구 청담동 1"))
        assertEquals("11680", AdministrativeRegions.sigunguCode("서울특별시 강남구 청담동 1"))
        assertEquals("41135", AdministrativeRegions.sigunguCode("경기도 성남시 분당구 정자동 1"))
        assertEquals("00", AdministrativeRegions.sidoCode(""))
        assertEquals("00000", AdministrativeRegions.sigunguCode("서울특별시"))
    }

    @Test
    fun `유치원이나 데이케어 카테고리만 지도에 노출한다`() {
        assertTrue(KindergartenSearchKeys.isShownOnMap(listOf("HOTEL", "daycare")))
        assertFalse(KindergartenSearchKeys.isShownOnMap(listOf("HOTEL", "GROOMING")))
        assertFalse(KindergartenSearchKeys.isShownOnMap(emptyList()))
    }
}
