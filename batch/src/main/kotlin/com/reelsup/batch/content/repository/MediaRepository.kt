package com.reelsup.batch.content.repository

import com.reelsup.common.entity.Media
import org.springframework.data.jpa.repository.JpaRepository

interface MediaRepository : JpaRepository<Media, Long> {
    fun findByContentId(contentId: Long): List<Media>
}
