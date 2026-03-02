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
        val body = ApiResponse.error(ErrorDetail.from(errorCode, message = ex.message, instance = request.requestURI))
        return ResponseEntity.status(errorCode.httpStatus).body(body)
    }

    override fun handleMethodArgumentNotValid(
        ex: MethodArgumentNotValidException,
        headers: HttpHeaders,
        status: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any>? {
        val errorCode = ErrorCode.INVALID_INPUT
        val body = errorBody(errorCode)
        return ResponseEntity.status(errorCode.httpStatus).headers(headers).body(body)
    }

    override fun handleHttpMessageNotReadable(
        ex: HttpMessageNotReadableException,
        headers: HttpHeaders,
        status: HttpStatusCode,
        request: WebRequest,
    ): ResponseEntity<Any>? {
        val errorCode = ErrorCode.INVALID_INPUT
        val body = errorBody(errorCode)
        return ResponseEntity.status(errorCode.httpStatus).headers(headers).body(body)
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(e: Exception): ResponseEntity<ApiResponse<Nothing>> {
        logger.error { "Unexpected error: ${e.message}\n${e.stackTraceToString()}" }
        val errorCode = ErrorCode.INTERNAL_ERROR
        val body = errorBody(errorCode)
        return ResponseEntity.status(errorCode.httpStatus).body(body)
    }

    private fun errorBody(errorCode: ErrorCode): ApiResponse<Nothing> = ApiResponse.error(ErrorDetail.from(errorCode))
}
