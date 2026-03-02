package com.reelsup.api.content.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Future
import jakarta.validation.constraints.NotNull
import java.time.LocalDateTime

@Schema(description = "콘텐츠 예약 게시 요청")
data class ScheduleContentRequest(
    @Schema(description = "예약 시간 (현재 시간 이후, ISO 8601)", example = "2026-03-08T15:00:00")
    @field:NotNull
    @field:Future
    val scheduledAt: LocalDateTime,
)
