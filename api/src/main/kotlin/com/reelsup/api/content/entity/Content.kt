package com.reelsup.api.content.entity

import com.reelsup.api.user.entity.User
import com.reelsup.common.entity.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.SQLRestriction
import java.time.LocalDateTime

@Entity
@Table(name = "contents")
@SQLRestriction("deleted_at IS NULL")
@Suppress("LongParameterList")
class Content(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    var user: User,
    @Column(length = 2200)
    var caption: String? = null,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: ContentStatus = ContentStatus.DRAFT,
    @Column(length = 500)
    var failReason: String? = null,
    var scheduledAt: LocalDateTime? = null,
    var publishedAt: LocalDateTime? = null,
    @Column(length = 255)
    var instagramMediaId: String? = null,
) : BaseEntity() {
    fun publish() {
        status = ContentStatus.PUBLISHING
    }

    fun completePublish(igMediaId: String) {
        status = ContentStatus.UPLOADED
        instagramMediaId = igMediaId
        publishedAt = LocalDateTime.now()
        failReason = null
    }

    fun failPublish(reason: String) {
        status = ContentStatus.FAILED
        failReason = reason
    }

    fun schedule(time: LocalDateTime) {
        status = ContentStatus.SCHEDULED
        scheduledAt = time
    }

    fun cancelSchedule() {
        status = ContentStatus.DRAFT
        scheduledAt = null
    }
}
