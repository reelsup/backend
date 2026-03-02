package com.reelsup.common.entity

import com.reelsup.common.enums.PublishAction
import com.reelsup.common.enums.PublishResultStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Table
import org.hibernate.annotations.SQLRestriction

@Entity
@Table(name = "publish_logs")
@SQLRestriction("deleted_at IS NULL")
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
) : BaseEntity()
