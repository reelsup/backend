package com.reelsup.batch.content.repository

import com.reelsup.common.entity.Content
import com.reelsup.common.enums.ContentStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDateTime

interface ContentRepository : JpaRepository<Content, Long> {
    @Query(
        "SELECT c FROM Content c WHERE c.status = :status AND c.scheduledAt <= :now",
    )
    fun findScheduledContentsDue(
        @Param("status") status: ContentStatus,
        @Param("now") now: LocalDateTime,
    ): List<Content>

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Content c SET c.status = :newStatus WHERE c.id = :id AND c.status IN :allowedStatuses")
    fun updateStatusIfAllowed(
        @Param("id") id: Long,
        @Param("newStatus") newStatus: ContentStatus,
        @Param("allowedStatuses") allowedStatuses: List<ContentStatus>,
    ): Int
}
