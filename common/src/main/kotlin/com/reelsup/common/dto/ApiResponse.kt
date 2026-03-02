package com.reelsup.common.dto

import java.time.LocalDateTime

data class ApiResponse<T>(
    val success: Boolean,
    val data: T?,
    val error: ErrorDetail?,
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

data class ErrorDetail(
    val code: String,
    val message: String,
    val type: String = "about:blank",
    val title: String,
    val status: Int,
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

data class ResponseMetadata(
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val requestId: String? = org.slf4j.MDC.get("requestId"),
    val pagination: PaginationInfo? = null,
)

data class PaginationInfo(
    val totalElements: Long,
    val totalPages: Int,
    val number: Int,
    val size: Int,
)
