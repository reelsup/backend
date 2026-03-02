package com.reelsup.api.content.repository

import com.reelsup.common.entity.Media
import com.reelsup.common.enums.MediaStatus
import com.reelsup.common.enums.MediaType
import org.springframework.data.jpa.repository.JpaRepository

interface MediaRepository : JpaRepository<Media, Long> {
    fun findByContentId(contentId: Long): List<Media>

    fun findByContentIdAndTypeIn(
        contentId: Long,
        types: List<MediaType>,
    ): List<Media>

    fun findByIdAndContentId(
        id: Long,
        contentId: Long,
    ): Media?

    fun existsByContentIdAndStatusNot(
        contentId: Long,
        status: MediaStatus,
    ): Boolean

    fun findByContentIdIn(contentIds: List<Long>): List<Media>
}
