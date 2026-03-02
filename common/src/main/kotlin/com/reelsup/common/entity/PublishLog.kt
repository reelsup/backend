package com.reelsup.common.entity

import com.reelsup.common.enums.PublishAction
import com.reelsup.common.enums.PublishResultStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity
@Table(name = "publish_logs")
class PublishLog(
    @Column(nullable = false)
    var contentId: Long,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    var action: PublishAction,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var result: PublishResultStatus,
    @Column(length = 255)
    var instagramMediaId: String? = null,
    @Column(length = 500)
    var failReason: String? = null,
    @Column(nullable = false, updatable = false)
    var createdAt: LocalDateTime = LocalDateTime.now(),
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0L
}
