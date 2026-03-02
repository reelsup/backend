package com.reelsup.api.content.dto

data class ContentListResponse(
    val stats: QuickStats,
    val content: List<ContentSummaryResponse>,
)

data class QuickStats(
    val draftCount: Long = 0,
    val scheduledCount: Long = 0,
    val uploadedCount: Long = 0,
)
