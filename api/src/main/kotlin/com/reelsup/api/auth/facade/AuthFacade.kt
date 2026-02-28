package com.reelsup.api.auth.facade

import com.reelsup.api.auth.dto.LoginRequest
import com.reelsup.api.auth.dto.RefreshRequest
import com.reelsup.api.auth.dto.TokenResponse
import com.reelsup.api.auth.service.AuthService
import com.reelsup.api.auth.validator.AuthValidator
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Component

@Component
class AuthFacade(
    private val authValidator: AuthValidator,
    private val authService: AuthService,
) {
    fun login(request: LoginRequest): TokenResponse {
        val payload = authValidator.validateLogin(request)
        return authService.login(request.provider, payload)
    }

    fun refresh(request: RefreshRequest): TokenResponse {
        val userId = authValidator.validateRefresh(request)
        return authService.refresh(userId)
    }

    fun logout(authentication: Authentication) {
        val userId = authValidator.validateLogout(authentication)
        authService.logout(userId)
    }
}
