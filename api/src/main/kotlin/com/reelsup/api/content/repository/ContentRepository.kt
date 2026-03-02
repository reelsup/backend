package com.reelsup.api.content.repository

import com.reelsup.api.content.entity.Content
import com.reelsup.api.content.entity.ContentStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ContentRepository : JpaRepository<Content, Long> {
    fun findByUserId(
        userId: Long,
        pageable: Pageable,
    ): Page<Content>

    fun findByUserIdAndStatus(
        userId: Long,
        status: ContentStatus,
        pageable: Pageable,
    ): Page<Content>

    @Query("SELECT c.status AS status, COUNT(c) AS cnt FROM Content c WHERE c.user.id = :userId GROUP BY c.status")
    fun countByUserIdGroupByStatus(
        @Param("userId") userId: Long,
    ): List<ContentStatusCountProjection>

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Content c SET c.status = :newStatus WHERE c.id = :id AND c.status IN :allowedStatuses")
    fun updateStatusIfAllowed(
        @Param("id") id: Long,
        @Param("newStatus") newStatus: ContentStatus,
        @Param("allowedStatuses") allowedStatuses: List<ContentStatus>,
    ): Int
}

interface ContentStatusCountProjection {
    val status: ContentStatus
    val cnt: Long
}
