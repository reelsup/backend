package com.reelsup.common.entity

import com.reelsup.common.enums.MediaStatus
import com.reelsup.common.enums.MediaType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.SQLRestriction

@Entity
@Table(name = "media")
@SQLRestriction("deleted_at IS NULL")
@Suppress("LongParameterList")
class Media(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "content_id", nullable = false)
    var content: Content,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    var type: MediaType,
    @Column(nullable = false, length = 1024)
    var url: String,
    @Column(nullable = false, length = 500)
    var originalFileName: String,
    @Column(nullable = false)
    var fileSize: Long,
    @Column(nullable = false)
    var sortOrder: Int = 0,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: MediaStatus = MediaStatus.PENDING,
    @Column(nullable = false, length = 1024)
    var storageKey: String = "",
) : BaseEntity() {
    fun confirmUpload() {
        status = MediaStatus.UPLOADED
    }
}
