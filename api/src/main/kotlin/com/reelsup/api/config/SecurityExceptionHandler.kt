package com.reelsup.api.config

import com.fasterxml.jackson.databind.ObjectMapper
import com.reelsup.common.exception.ErrorCode
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.MediaType
import org.springframework.http.ProblemDetail
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.stereotype.Component

@Component
class SecurityExceptionHandler(
    private val objectMapper: ObjectMapper,
) : AuthenticationEntryPoint,
    AccessDeniedHandler {
    override fun commence(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authException: AuthenticationException,
    ) {
        writeErrorResponse(response, ErrorCode.UNAUTHORIZED)
    }

    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        accessDeniedException: AccessDeniedException,
    ) {
        writeErrorResponse(response, ErrorCode.ACCESS_DENIED)
    }

    private fun writeErrorResponse(
        response: HttpServletResponse,
        errorCode: ErrorCode,
    ) {
        val problemDetail =
            ProblemDetail
                .forStatusAndDetail(errorCode.httpStatus, errorCode.message)
                .apply {
                    title = errorCode.title
                    setProperty("code", errorCode.code)
                }
        response.status = errorCode.httpStatus.value()
        response.contentType = MediaType.APPLICATION_PROBLEM_JSON_VALUE
        response.characterEncoding = "UTF-8"
        objectMapper.writeValue(response.writer, problemDetail)
    }
}
