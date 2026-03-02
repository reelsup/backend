package com.reelsup.api.exception

import com.reelsup.common.dto.ApiResponse
import com.reelsup.common.dto.ErrorDetail
import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode
import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatusCode
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.WebRequest
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

private val logger = KotlinLogging.logger {}

@RestControllerAdvice
class GlobalExceptionHandler : ResponseEntityExceptionHandler() {
    @ExceptionHandler(BusinessException::class)
    fun handleBusiness(
        ex: BusinessException,
        request: HttpServletRequest,
    ): ResponseEntity<ApiResponse<Nothing>> {
        val errorCode = ex.errorCode
        return ResponseEntity
            .status(errorCode.httpStatus)
            .body(ApiResponse.error(ErrorDetail.from(errorCode, message = ex.message, instance = request.requestURI)))
    }

    override fun handleMethodArgumentNotValid(
        ex: MethodArgumentNotValidException,
        headers: HttpHeaders,
        status: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any>? =
        ResponseEntity
            .status(ErrorCode.INVALID_INPUT.httpStatus)
            .headers(headers)
            .body(errorBody(ErrorCode.INVALID_INPUT))

    override fun handleHttpMessageNotReadable(
        ex: HttpMessageNotReadableException,
        headers: HttpHeaders,
        status: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any>? =
        ResponseEntity
            .status(ErrorCode.INVALID_INPUT.httpStatus)
            .headers(headers)
            .body(errorBody(ErrorCode.INVALID_INPUT))

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(e: Exception): ResponseEntity<ApiResponse<Nothing>> {
        logger.error { "Unexpected error: ${e.message}\n${e.stackTraceToString()}" }
        return ResponseEntity.status(ErrorCode.INTERNAL_ERROR.httpStatus).body(errorBody(ErrorCode.INTERNAL_ERROR))
    }

    private fun errorBody(errorCode: ErrorCode): ApiResponse<Nothing> = ApiResponse.error(ErrorDetail.from(errorCode))
}
