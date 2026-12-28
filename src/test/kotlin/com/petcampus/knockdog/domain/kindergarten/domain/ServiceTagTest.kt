package com.petcampus.knockdog.domain.kindergarten.domain

import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ServiceTagTest {
    private fun hours(
        open: String,
        close: String,
        name: String = "DEFAULT",
        offdays: List<DayOfWeek> = emptyList(),
    ) = KindergartenBusinessHour(
        name,
        LocalTime.parse(open),
        LocalTime.parse(close),
        LocalTime.parse(open),
        LocalTime.parse(close),
        offdays,
    )

    private val mondayOneAm = LocalDateTime.of(2026, 12, 28, 1, 0)

    @Test
    fun `묶음 태그는 여러 크롤링 코드에 대응한다`() {
        assertEquals(setOf("PLAYGROUND", "INDOOR_PLAYGROUND", "OUTDOOR_PLAYGROUND"), ServiceTag.PLAYGROUND.optionCodes)
        assertEquals(setOf("DOG_FREE", "GENERAL"), ServiceTag.ALL_BREEDS.optionCodes)
        assertEquals(setOf("PICK_DROP", "PAID_PICKUP", "FREE_PICKUP"), ServiceTag.PICKDROP.optionCodes)
        assertEquals(KindergartenOptionGroup.DOG_SERVICE, ServiceTag.HOTEL.optionGroup)
    }

    @Test
    fun `크롤링 데이터의 강아지 서비스 값은 모두 태그에 대응한다`() {
        val codes =
            "STAY_24H TEMPERAMENT SPLIT_CLASS HOTEL DAYCARE WALK BATH_SERVICE TRAINING BEHAVIOR_CORRECTION " +
                "VET_LINKED AQUA_FITNESS REHABILITATION GROOMING MASSAGE AQUAL_FITNESS"
        val known = ServiceTag.entries.filter { it.optionGroup == KindergartenOptionGroup.DOG_SERVICE }.flatMap { it.optionCodes }

        assertTrue(known.containsAll(codes.split(" ")))
    }

    @Test
    fun `응답 태그는 선언 순서가 아닌 화면 순서로 중복 없이 돌려준다`() {
        val tags =
            ServiceTag.displayed(
                listOf(
                    KindergartenOption(KindergartenOptionGroup.VISITOR_AMENITY, "VALET"),
                    KindergartenOption(KindergartenOptionGroup.DOG_SERVICE, "HOTEL"),
                    KindergartenOption(KindergartenOptionGroup.DOG_BREED, "DOG_FREE"),
                ),
                productTypes = setOf("COUNT_TICKET"),
            )

        assertEquals(listOf(ServiceTag.ALL_BREEDS, ServiceTag.VALET, ServiceTag.HOTEL, ServiceTag.COUNT_TICKET), tags)
    }

    @Test
    fun `새벽까지 영업하면 자정 이후에도 영업중이고 늦은 하원이다`() {
        val overnight = listOf(hours("20:00", "02:00"))

        assertTrue(ServiceTag.OPEN_NOW.matchesHours(overnight, mondayOneAm))
        assertTrue(ServiceTag.LATE_PICK_UP.matchesHours(overnight, mondayOneAm))
        assertEquals("02:00에 영업 종료", BusinessStatus.of(overnight, mondayOneAm).description)
    }

    @Test
    fun `기본 영업시간이 휴무면 다른 항목을 쓴다`() {
        val profiles =
            listOf(
                hours("09:00", "18:00", offdays = listOf(DayOfWeek.MONDAY)),
                hours("10:00", "17:00", name = "HOTEL"),
            )

        val status = BusinessStatus.of(profiles, LocalDateTime.of(2026, 12, 28, 9, 30))

        assertEquals(BusinessStatusCode.BEFORE_OPEN, status.code)
        assertEquals("오늘 10:00 영업 시작", status.description)
    }

    @Test
    fun `영업시간 정보가 없으면 코드 없이 휴무로 본다`() {
        val status = BusinessStatus.of(emptyList(), mondayOneAm)

        assertEquals("오늘 휴무", status.title)
        assertEquals("영업시간 정보 없음", status.description)
        assertNull(status.code)
    }
}
