package com.reelsup.common.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDateTime

@Schema(description = "공통 API 응답 래퍼")
data class ApiResponse<T>(
    @Schema(description = "요청 성공 여부", example = "true")
    val success: Boolean,
    @Schema(description = "응답 데이터")
    val data: T?,
    @Schema(description = "에러 상세 (실패 시)")
    val error: ErrorDetail?,
    @Schema(description = "응답 메타데이터")
    val metadata: ResponseMetadata,
) {
    companion object {
        fun <T> success(data: T): ApiResponse<T> =
            ApiResponse(
                success = true,
                data = data,
                error = null,
                metadata = ResponseMetadata(),
            )

        fun <T> success(
            data: T,
            pagination: PaginationInfo,
        ): ApiResponse<T> =
            ApiResponse(
                success = true,
                data = data,
                error = null,
                metadata = ResponseMetadata(pagination = pagination),
            )

        fun error(errorDetail: ErrorDetail): ApiResponse<Nothing> =
            ApiResponse(
                success = false,
                data = null,
                error = errorDetail,
                metadata = ResponseMetadata(),
            )
    }
}

@Schema(description = "에러 상세 정보 (RFC 9457 ProblemDetail 기반)")
data class ErrorDetail(
    @Schema(description = "에러 코드", example = "U001")
    val code: String,
    @Schema(description = "에러 메시지", example = "사용자를 찾을 수 없습니다")
    val message: String,
    @Schema(description = "에러 타입 URI", example = "about:blank")
    val type: String = "about:blank",
    @Schema(description = "에러 제목", example = "Not Found")
    val title: String,
    @Schema(description = "HTTP 상태 코드", example = "404")
    val status: Int,
    @Schema(description = "요청 URI", example = "/api/v1/users/999")
    val instance: String? = null,
) {
    companion object {
        fun from(
            errorCode: com.reelsup.common.exception.ErrorCode,
            message: String = errorCode.message,
            instance: String? = null,
        ): ErrorDetail =
            ErrorDetail(
                code = errorCode.code,
                message = message,
                title = errorCode.title,
                status = errorCode.httpStatus.value(),
                instance = instance,
            )
    }
}

@Schema(description = "응답 메타데이터")
data class ResponseMetadata(
    @Schema(description = "응답 생성 시각", example = "2026-03-02T12:00:00")
    val timestamp: LocalDateTime = LocalDateTime.now(),
    @Schema(description = "요청 추적 ID", example = "550e8400-e29b-41d4-a716-446655440000")
    val requestId: String? = org.slf4j.MDC.get("requestId"),
    @Schema(description = "페이지네이션 정보")
    val pagination: PaginationInfo? = null,
)

@Schema(description = "페이지네이션 정보")
data class PaginationInfo(
    @Schema(description = "전체 항목 수", example = "42")
    val totalElements: Long,
    @Schema(description = "전체 페이지 수", example = "5")
    val totalPages: Int,
    @Schema(description = "현재 페이지 번호 (0부터 시작)", example = "0")
    val number: Int,
    @Schema(description = "페이지 크기", example = "10")
    val size: Int,
)
