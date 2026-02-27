package com.reelsup.api.filter

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.MDC
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class MdcLoggingFilter : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        try {
            val requestId = request.getHeader(HEADER_REQUEST_ID) ?: UUID.randomUUID().toString()
            MDC.put(MDC_REQUEST_ID, requestId)
            response.setHeader(HEADER_REQUEST_ID, requestId)
            filterChain.doFilter(request, response)
        } finally {
            MDC.clear()
        }
    }

    companion object {
        private const val HEADER_REQUEST_ID = "X-Request-ID"
        private const val MDC_REQUEST_ID = "requestId"
    }
}
