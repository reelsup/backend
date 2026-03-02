package com.reelsup.api.config

import com.reelsup.common.dto.ApiResponse
import com.reelsup.common.dto.PaginatedResult
import com.reelsup.common.dto.PaginationInfo
import org.springframework.core.MethodParameter
import org.springframework.http.MediaType
import org.springframework.http.converter.HttpMessageConverter
import org.springframework.http.server.ServerHttpRequest
import org.springframework.http.server.ServerHttpResponse
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice

@RestControllerAdvice(basePackages = ["com.reelsup.api"])
class ApiResponseAdvice : ResponseBodyAdvice<Any> {
    override fun supports(
        returnType: MethodParameter,
        converterType: Class<out HttpMessageConverter<*>>,
    ): Boolean = true

    override fun beforeBodyWrite(
        body: Any?,
        returnType: MethodParameter,
        selectedContentType: MediaType,
        selectedConverterType: Class<out HttpMessageConverter<*>>,
        request: ServerHttpRequest,
        response: ServerHttpResponse,
    ): Any? =
        when {
            body == null || body is String || body is ApiResponse<*> -> body
            body is PaginatedResult<*> ->
                ApiResponse.success(
                    body.data,
                    PaginationInfo(
                        totalElements = body.totalElements,
                        totalPages = body.totalPages,
                        number = body.number,
                        size = body.size,
                    ),
                )
            else -> ApiResponse.success(body)
        }
}
