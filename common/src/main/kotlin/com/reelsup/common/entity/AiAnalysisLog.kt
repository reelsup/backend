package com.reelsup.common.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.SQLRestriction

@Entity
@Table(name = "ai_analysis_logs")
@SQLRestriction("deleted_at IS NULL")
class AiAnalysisLog(
    @Column(nullable = false)
    var contentId: Long,
    @Column(nullable = false)
    var userId: Long,
    @Column(nullable = false, columnDefinition = "TEXT")
    var captions: String,
    @Column(nullable = false, columnDefinition = "TEXT")
    var hashtags: String,
) : BaseEntity()
