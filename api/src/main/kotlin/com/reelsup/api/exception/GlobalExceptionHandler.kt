package com.reelsup.api.exception

import com.reelsup.common.exception.ErrorCode
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

private val logger = KotlinLogging.logger {}

@RestControllerAdvice
class GlobalExceptionHandler : ResponseEntityExceptionHandler() {
    // BusinessException은 ErrorResponseException을 상속하므로
    // ResponseEntityExceptionHandler가 자동으로 ProblemDetail 응답 생성

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(e: Exception): ProblemDetail {
        logger.error { "Unexpected error: ${e.message}\n${e.stackTraceToString()}" }
        val errorCode = ErrorCode.INTERNAL_ERROR
        return ProblemDetail
            .forStatusAndDetail(errorCode.httpStatus, errorCode.message)
            .apply {
                title = errorCode.title
                setProperty("code", errorCode.code)
            }
    }
}
