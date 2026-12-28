package com.petcampus.knockdog.domain.kindergarten.domain

private val REPRESENTATIVE_PROFILES = listOf("default", "기본", "kindergarten", "daycare")
private const val SUSPENDED_PROFILE = "휴업중"

fun List<KindergartenBusinessHour>.representative(): KindergartenBusinessHour? {
    val byName = associateBy { it.name.trim().lowercase() }
    if (SUSPENDED_PROFILE in byName) return null
    return REPRESENTATIVE_PROFILES.firstNotNullOfOrNull { byName[it] }
}
