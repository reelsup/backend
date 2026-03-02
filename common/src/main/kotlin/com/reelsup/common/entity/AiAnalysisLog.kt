package com.reelsup.common.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity
@Table(name = "ai_analysis_logs")
class AiAnalysisLog(
    @Column(nullable = false)
    var contentId: Long,
    @Column(nullable = false)
    var userId: Long,
    @Column(nullable = false, columnDefinition = "TEXT")
    var captions: String,
    @Column(nullable = false, columnDefinition = "TEXT")
    var hashtags: String,
    @Column(nullable = false, updatable = false)
    var createdAt: LocalDateTime = LocalDateTime.now(),
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0L
}
