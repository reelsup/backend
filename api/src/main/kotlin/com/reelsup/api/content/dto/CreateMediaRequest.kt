package com.reelsup.api.content.dto

import com.reelsup.api.content.entity.MediaType
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive

data class CreateMediaRequest(
    @field:NotNull
    val type: MediaType,
    @field:NotBlank
    val originalFileName: String,
    @field:NotNull
    @field:Positive
    val fileSize: Long,
)
