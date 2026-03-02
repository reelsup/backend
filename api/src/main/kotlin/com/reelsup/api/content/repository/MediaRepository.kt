package com.reelsup.api.content.repository

import com.reelsup.api.content.entity.Media
import com.reelsup.api.content.entity.MediaStatus
import com.reelsup.api.content.entity.MediaType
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
