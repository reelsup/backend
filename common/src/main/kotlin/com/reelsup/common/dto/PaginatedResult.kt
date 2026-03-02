package com.reelsup.common.dto

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "페이지네이션 결과 (Service 계층 반환용)")
data class PaginatedResult<T>(
    @Schema(description = "페이지 데이터")
    val data: T,
    @Schema(description = "전체 항목 수", example = "42")
    val totalElements: Long,
    @Schema(description = "전체 페이지 수", example = "5")
    val totalPages: Int,
    @Schema(description = "현재 페이지 번호 (0부터 시작)", example = "0")
    val number: Int,
    @Schema(description = "페이지 크기", example = "10")
    val size: Int,
)
