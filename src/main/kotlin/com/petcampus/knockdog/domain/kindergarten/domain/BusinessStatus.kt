package com.petcampus.knockdog.domain.kindergarten.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class BusinessStatusCode { OPEN, BEFORE_OPEN, DAY_OFF, CLOSED }

data class BusinessStatus(
    val title: String,
    val description: String,
    val code: BusinessStatusCode?,
) {
    val isOpen: Boolean
        get() = code == BusinessStatusCode.OPEN

    companion object {
        private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")
        private const val SEARCH_DAYS_AHEAD = 14L
        private const val DEFAULT_PROFILE = "DEFAULT"

        fun of(
            profiles: List<KindergartenBusinessHour>,
            now: LocalDateTime,
        ): BusinessStatus {
            val today = now.toLocalDate()
            val yesterdayShift = shiftOn(profiles, today.minusDays(1))
            if (yesterdayShift != null && yesterdayShift.crossesMidnight && yesterdayShift.contains(now)) {
                return open(yesterdayShift.close)
            }

            val todayShift = shiftOn(profiles, today)
            if (todayShift != null && todayShift.contains(now)) return open(todayShift.close)
            if (todayShift != null && now.toLocalTime().isBefore(todayShift.open)) {
                return BusinessStatus(
                    "영업 종료",
                    "오늘 ${TIME_FORMAT.format(todayShift.open)} 영업 시작",
                    BusinessStatusCode.BEFORE_OPEN,
                )
            }

            val title = if (todayShift == null) "오늘 휴무" else "영업 종료"
            val code = if (todayShift == null) BusinessStatusCode.DAY_OFF else BusinessStatusCode.CLOSED
            for (daysAhead in 1..SEARCH_DAYS_AHEAD) {
                val date = today.plusDays(daysAhead)
                val shift = shiftOn(profiles, date) ?: continue
                val day = if (daysAhead == 1L) "내일" else date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.KOREAN)
                return BusinessStatus(title, "$day ${TIME_FORMAT.format(shift.open)} 영업 시작", code)
            }
            return BusinessStatus(title, "영업시간 정보 없음", code.takeUnless { todayShift == null })
        }

        fun rangeOn(
            profiles: List<KindergartenBusinessHour>,
            date: LocalDate,
        ): KindergartenBusinessHour.TimeRange? {
            val chosen =
                profiles.firstOrNull { it.name.equals(DEFAULT_PROFILE, ignoreCase = true) && !it.isOffday(date.dayOfWeek) }
                    ?: profiles.firstOrNull { !it.isOffday(date.dayOfWeek) }
                    ?: return null
            val isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
            val open = if (isWeekend) chosen.weekendOpen else chosen.weekdayOpen
            val close = if (isWeekend) chosen.weekendClose else chosen.weekdayClose
            if (open == null || close == null) return null
            if (open == close && open != LocalTime.MIDNIGHT) return null
            return KindergartenBusinessHour.TimeRange(open, close)
        }

        private fun shiftOn(
            profiles: List<KindergartenBusinessHour>,
            date: LocalDate,
        ): Shift? = rangeOn(profiles, date)?.let { Shift(date, it.start, it.end) }

        private fun open(close: LocalTime) = BusinessStatus("영업중", "${TIME_FORMAT.format(close)}에 영업 종료", BusinessStatusCode.OPEN)

        private data class Shift(
            val date: LocalDate,
            val open: LocalTime,
            val close: LocalTime,
        ) {
            val crossesMidnight: Boolean
                get() = !close.isAfter(open)

            fun contains(now: LocalDateTime): Boolean {
                val closeDate = if (crossesMidnight) date.plusDays(1) else date
                return !now.isBefore(LocalDateTime.of(date, open)) && now.isBefore(LocalDateTime.of(closeDate, close))
            }
        }
    }
}
