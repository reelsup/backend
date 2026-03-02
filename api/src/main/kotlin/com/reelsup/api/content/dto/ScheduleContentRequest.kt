package com.reelsup.api.content.dto

import jakarta.validation.constraints.Future
import jakarta.validation.constraints.NotNull
import java.time.LocalDateTime

data class ScheduleContentRequest(
    @field:NotNull
    @field:Future
    val scheduledAt: LocalDateTime,
)
