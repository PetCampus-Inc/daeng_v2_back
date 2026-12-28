package com.petcampus.knockdog.domain.kindergarten.adapter.outbound.bookmark

import com.petcampus.knockdog.domain.bookmark.application.port.output.LoadBookmarkPort
import com.petcampus.knockdog.domain.kindergarten.application.port.output.LoadBookmarkedKindergartensPort
import org.springframework.stereotype.Component

@Component
class BookmarkedKindergartensAdapter(
    private val loadBookmarkPort: LoadBookmarkPort,
) : LoadBookmarkedKindergartensPort {
    override fun findBookmarkedIds(userCode: String): Set<String> =
        loadBookmarkPort.findAllByUserCode(userCode).map { it.kindergartenId }.toSet()
}
