package com.reelsup.api.exception

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpStatus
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
        return ProblemDetail
            .forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "서버 내부 오류가 발생했습니다",
            ).apply {
                title = "Internal Server Error"
                setProperty("code", "C002")
            }
    }
}
