package com.petcampus.knockdog.domain.kindergarten.domain

import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
    fun `대표 영업시간이 휴무면 카페 같은 다른 서비스 시간을 빌려오지 않는다`() {
        val weekend = listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        val profiles = listOf(hours("09:00", "18:00", offdays = weekend), hours("10:00", "17:00", name = "CAFE"))

        assertFalse(ServiceTag.WEEKEND_OPEN.matchesHours(profiles, mondayOneAm))
        assertEquals(BusinessStatusCode.DAY_OFF, BusinessStatus.of(profiles, LocalDateTime.of(2027, 1, 2, 12, 0)).code)
    }

    @Test
    fun `대표 영업시간이 없으면 유치원 영업시간을 쓰고 다른 서비스만 있으면 정보가 없다`() {
        val now = LocalDateTime.of(2026, 12, 28, 12, 0)
        val kindergarten = listOf(hours("00:00", "00:00", name = "GROOMING"), hours("09:00", "18:00", name = "KINDERGARTEN"))

        assertEquals("18:00에 영업 종료", BusinessStatus.of(kindergarten, now).description)
        assertFalse(ServiceTag.OPEN_NOW.matchesHours(listOf(hours("09:00", "18:00", name = "HOTEL")), now))
    }

    @Test
    fun `유치원 영업시간이 있으면 DEFAULT보다 먼저 본다`() {
        val profiles = listOf(hours("00:00", "00:00"), hours("08:00", "19:00", name = "KINDERGARTEN"))
        val now = LocalDateTime.of(2026, 12, 28, 12, 0)

        assertEquals("19:00에 영업 종료", BusinessStatus.of(profiles, now).description)
        assertFalse(ServiceTag.LATE_PICK_UP.matchesHours(profiles, now))
        assertEquals(
            "19:00에 영업 종료",
            KindergartenOperatingStatusCalculator.calculate(profiles, now).description,
        )
    }

    @Test
    fun `휴업중인 곳은 영업시간이 있어도 영업 조건에 걸리지 않는다`() {
        val suspended = listOf(hours("10:00", "21:00", name = "휴업중"), hours("10:00", "21:00"))
        val now = LocalDateTime.of(2026, 12, 28, 12, 0)

        listOf(ServiceTag.OPEN_NOW, ServiceTag.WEEKEND_OPEN, ServiceTag.LATE_PICK_UP).forEach {
            assertFalse(it.matchesHours(suspended, now), it.name)
        }
        assertEquals("영업시간 정보 없음", BusinessStatus.of(suspended, now).description)
    }

    @Test
    fun `영업시간 정보가 없으면 코드 없이 휴무로 본다`() {
        val status = BusinessStatus.of(emptyList(), mondayOneAm)

        assertEquals("오늘 휴무", status.title)
        assertEquals("영업시간 정보 없음", status.description)
        assertNull(status.code)
    }
}
