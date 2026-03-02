package com.reelsup.api.config

import com.fasterxml.jackson.databind.ObjectMapper
import com.reelsup.common.dto.ApiResponse
import com.reelsup.common.dto.ErrorDetail
import com.reelsup.common.exception.ErrorCode
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.MediaType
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
        val errorCode =
            (request.getAttribute(JwtAuthenticationFilter.JWT_ERROR_CODE_ATTR) as? ErrorCode)
                ?: ErrorCode.UNAUTHORIZED
        writeErrorResponse(response, errorCode, request)
    }

    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        accessDeniedException: AccessDeniedException,
    ) {
        writeErrorResponse(response, ErrorCode.ACCESS_DENIED, request)
    }

    private fun writeErrorResponse(
        response: HttpServletResponse,
        errorCode: ErrorCode,
        request: HttpServletRequest,
    ) {
        val body = ApiResponse.error(ErrorDetail.from(errorCode, instance = request.requestURI))
        response.status = errorCode.httpStatus.value()
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.characterEncoding = "UTF-8"
        objectMapper.writeValue(response.writer, body)
    }
}
