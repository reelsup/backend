package com.reelsup.api.auth.facade

import com.reelsup.api.auth.dto.LoginRequest
import com.reelsup.api.auth.dto.RefreshRequest
import com.reelsup.api.auth.dto.TokenResponse
import com.reelsup.api.auth.service.AuthService
import org.springframework.stereotype.Component

@Component
class AuthFacade(
    private val authService: AuthService,
) {
    fun login(request: LoginRequest): TokenResponse = authService.login(request)

    fun refresh(request: RefreshRequest): TokenResponse = authService.refresh(request)

    fun logout(userId: Long) = authService.logout(userId)
}
