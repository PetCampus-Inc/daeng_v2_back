package com.petcampus.knockdog.domain.kindergarten.application.port.output

interface LoadBookmarkedKindergartensPort {
    fun findBookmarkedIds(userCode: String): Set<String>
}
