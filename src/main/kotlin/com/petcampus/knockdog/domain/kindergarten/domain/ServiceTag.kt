package com.petcampus.knockdog.domain.kindergarten.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class ServiceTagGroup { SIZE, SERVICE_TYPE, OPERATING_HOURS, CARE, SAFETY_FACILITY, CONVENIENCE }

enum class ServiceTag(
    val label: String,
    val group: ServiceTagGroup?,
    val optionGroup: KindergartenOptionGroup? = null,
    val optionCodes: Set<String> = emptySet(),
    val productType: String? = null,
    val usesBusinessHours: Boolean = false,
) {
    OPEN_NOW("영업중", ServiceTagGroup.OPERATING_HOURS, usesBusinessHours = true),
    OPEN_HOLIDAY("공휴일 영업", ServiceTagGroup.OPERATING_HOURS),
    WEEKEND_OPEN("주말 영업", ServiceTagGroup.OPERATING_HOURS, usesBusinessHours = true),
    EARLY_DROP_OFF("이른 등원", ServiceTagGroup.OPERATING_HOURS, usesBusinessHours = true),
    LATE_PICK_UP("늦은 하원", ServiceTagGroup.OPERATING_HOURS, usesBusinessHours = true),
    ALL_BREEDS("견종무관(일반)", ServiceTagGroup.SIZE, KindergartenOptionGroup.DOG_BREED, setOf("DOG_FREE", "GENERAL")),
    SMALL_DOG_ONLY("소형견 전용", ServiceTagGroup.SIZE, KindergartenOptionGroup.DOG_BREED, setOf("SMALL_DOG_ONLY", "SMALL_DOG")),
    MEDIUM_LARGE_DOG_ONLY(
        "중대형견 전용",
        ServiceTagGroup.SIZE,
        KindergartenOptionGroup.DOG_BREED,
        setOf("MEDIUM_LARGE_DOG_ONLY", "MEDIUM_LARGE_DOG"),
    ),
    CAT("고양이", null, KindergartenOptionGroup.DOG_BREED, setOf("CAT")),
    DAYCARE("데이케어", ServiceTagGroup.SERVICE_TYPE, KindergartenOptionGroup.DOG_SERVICE, setOf("DAYCARE")),
    HOTEL("호텔링", ServiceTagGroup.SERVICE_TYPE, KindergartenOptionGroup.DOG_SERVICE, setOf("HOTEL")),
    STAY_24H("24시간 상주", ServiceTagGroup.CARE, KindergartenOptionGroup.DOG_SERVICE, setOf("STAY_24H")),
    TEMPERAMENT("성향분석", ServiceTagGroup.CARE, KindergartenOptionGroup.DOG_SERVICE, setOf("TEMPERAMENT")),
    SPLIT_CLASS("분반돌봄", ServiceTagGroup.CARE, KindergartenOptionGroup.DOG_SERVICE, setOf("SPLIT_CLASS")),
    BATH_SERVICE("목욕", ServiceTagGroup.CARE, KindergartenOptionGroup.DOG_SERVICE, setOf("BATH_SERVICE", "BATH")),
    WALK("산책", ServiceTagGroup.CARE, KindergartenOptionGroup.DOG_SERVICE, setOf("WALK")),
    TRAINING("훈련", ServiceTagGroup.SERVICE_TYPE, KindergartenOptionGroup.DOG_SERVICE, setOf("TRAINING")),
    GROOMING("미용", ServiceTagGroup.SERVICE_TYPE, KindergartenOptionGroup.DOG_SERVICE, setOf("GROOMING")),
    REHABILITATION("재활", ServiceTagGroup.SERVICE_TYPE, KindergartenOptionGroup.DOG_SERVICE, setOf("REHABILITATION", "REHAB")),
    NON_SLIP("미끄럼방지", ServiceTagGroup.SAFETY_FACILITY, KindergartenOptionGroup.SAFETY_FACILITY, setOf("NON_SLIP")),
    CCTV("CCTV", ServiceTagGroup.SAFETY_FACILITY, KindergartenOptionGroup.SAFETY_FACILITY, setOf("CCTV")),
    PLAYGROUND(
        "놀이터",
        ServiceTagGroup.SAFETY_FACILITY,
        KindergartenOptionGroup.SAFETY_FACILITY,
        setOf("PLAYGROUND", "INDOOR_PLAYGROUND", "OUTDOOR_PLAYGROUND"),
    ),
    ROOFTOP_TERRACE(
        "루프탑&테라스",
        ServiceTagGroup.SAFETY_FACILITY,
        KindergartenOptionGroup.SAFETY_FACILITY,
        setOf("ROOFTOP_TERRACE", "ROOFTOP", "TERRACE"),
    ),
    TRAINING_GROUND_YARD(
        "운동장&마당",
        ServiceTagGroup.SAFETY_FACILITY,
        KindergartenOptionGroup.SAFETY_FACILITY,
        setOf("TRAINING_GROUND_YARD", "EXERCISE_YARD", "TRAINING_GROUND", "YARD"),
    ),
    PAID_PICKUP("유료 픽드랍", ServiceTagGroup.CONVENIENCE, KindergartenOptionGroup.VISITOR_AMENITY, setOf("PAID_PICKUP")),
    FREE_PICKUP("무료 픽드랍", ServiceTagGroup.CONVENIENCE, KindergartenOptionGroup.VISITOR_AMENITY, setOf("FREE_PICKUP")),
    PICKDROP("픽드랍", ServiceTagGroup.CONVENIENCE, KindergartenOptionGroup.VISITOR_AMENITY, setOf("PICK_DROP", "PAID_PICKUP", "FREE_PICKUP")),
    DIARY("1:1 알림장", ServiceTagGroup.CONVENIENCE, KindergartenOptionGroup.VISITOR_AMENITY, setOf("DIARY")),
    DOG_SHOP("강아지 용품", ServiceTagGroup.CONVENIENCE, KindergartenOptionGroup.VISITOR_AMENITY, setOf("DOG_SHOP", "DOG_GOODS")),
    DOG_CAFE("강아지 카페", ServiceTagGroup.CONVENIENCE, KindergartenOptionGroup.VISITOR_AMENITY, setOf("DOG_CAFE")),
    PARKING("주차장", ServiceTagGroup.CONVENIENCE, KindergartenOptionGroup.VISITOR_AMENITY, setOf("PARKING")),
    VALET("발렛파킹", ServiceTagGroup.CONVENIENCE, KindergartenOptionGroup.VISITOR_AMENITY, setOf("VALET")),
    GUARDIAN_ETC("기타", null),
    SWIMMING_POOL("수영장", ServiceTagGroup.SAFETY_FACILITY, KindergartenOptionGroup.SAFETY_FACILITY, setOf("SWIMMING_POOL")),
    PRIVATE_ROOM("개별 룸", ServiceTagGroup.SAFETY_FACILITY, KindergartenOptionGroup.SAFETY_FACILITY, setOf("PRIVATE_ROOM")),
    ROOM_ETC("기타", null),
    TRAINER("훈련사", null),
    PET_CARE_MANAGER("반려동물관리사", null),
    VET("수의사", null),
    STAFF_ETC("기타", null),
    AQUAL_FITNESS("수중 피트니스", null, KindergartenOptionGroup.DOG_SERVICE, setOf("AQUA_FITNESS", "AQUAL_FITNESS")),
    MASSAGE("마사지", null, KindergartenOptionGroup.DOG_SERVICE, setOf("MASSAGE")),
    BEHAVIOR_CORRECTION("행동교정", null, KindergartenOptionGroup.DOG_SERVICE, setOf("BEHAVIOR_CORRECTION", "BEHAVIOR")),
    VET_LINKED("병원 연계", null, KindergartenOptionGroup.DOG_SERVICE, setOf("VET_LINKED", "HOSPITAL")),
    DOG_SERVICE_ETC("기타", null),
    FACILITY_ETC("기타", null),
    COUNT_TICKET("횟수권", null, productType = "COUNT_TICKET"),
    MONTHLY_TICKET("정기권", null, productType = "MONTHLY_TICKET"),
    MEMBERSHIP("멤버십", null, productType = "MEMBERSHIP"),
    ;

    fun matchesHours(
        profiles: List<KindergartenBusinessHour>,
        now: LocalDateTime,
    ): Boolean =
        when (this) {
            OPEN_NOW -> BusinessStatus.of(profiles, now).opensNow()
            WEEKEND_OPEN -> weeklyRanges(profiles, REFERENCE_SATURDAY, days = 2).isNotEmpty()
            EARLY_DROP_OFF -> weeklyRanges(profiles).any { !it.start.isAfter(EARLY_DROP_OFF_TIME) }
            LATE_PICK_UP -> weeklyRanges(profiles).any { !it.end.isAfter(it.start) || !it.end.isBefore(LATE_PICK_UP_TIME) }
            else -> false
        }

    private fun weeklyRanges(
        profiles: List<KindergartenBusinessHour>,
        from: LocalDate = REFERENCE_MONDAY,
        days: Int = DayOfWeek.entries.size,
    ) = (0 until days).mapNotNull { BusinessStatus.rangeOn(profiles, from.plusDays(it.toLong())) }

    companion object {
        private val REFERENCE_MONDAY = LocalDate.of(2024, 1, 1)
        private val REFERENCE_SATURDAY = LocalDate.of(2024, 1, 6)
        private val EARLY_DROP_OFF_TIME = LocalTime.of(8, 0)
        private val LATE_PICK_UP_TIME = LocalTime.of(20, 0)

        private val DISPLAY_ORDER by lazy {
            listOf(
                ALL_BREEDS,
                SMALL_DOG_ONLY,
                MEDIUM_LARGE_DOG_ONLY,
                CAT,
                VALET,
                DIARY,
                STAY_24H,
                TEMPERAMENT,
                SPLIT_CLASS,
                HOTEL,
                DAYCARE,
                BATH_SERVICE,
                AQUAL_FITNESS,
                MASSAGE,
                GROOMING,
                TRAINING,
                BEHAVIOR_CORRECTION,
                WALK,
                REHABILITATION,
                VET_LINKED,
                PARKING,
                DOG_CAFE,
                DOG_SHOP,
                PICKDROP,
                NON_SLIP,
                CCTV,
                PLAYGROUND,
                ROOFTOP_TERRACE,
                TRAINING_GROUND_YARD,
                SWIMMING_POOL,
                PRIVATE_ROOM,
                COUNT_TICKET,
                MONTHLY_TICKET,
                MEMBERSHIP,
            )
        }

        fun displayed(
            options: List<KindergartenOption>,
            productTypes: Set<String>,
        ): List<ServiceTag> =
            DISPLAY_ORDER.filter { tag ->
                options.any { it.group == tag.optionGroup && it.code in tag.optionCodes } ||
                    tag.productType in productTypes &&
                    tag.productType != null
            }
    }
}
