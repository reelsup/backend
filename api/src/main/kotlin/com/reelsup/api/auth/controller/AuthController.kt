package com.reelsup.api.auth.controller

import com.reelsup.api.auth.dto.LoginRequest
import com.reelsup.api.auth.dto.RefreshRequest
import com.reelsup.api.auth.dto.TokenResponse
import com.reelsup.api.auth.exception.AuthInvalidTokenException
import com.reelsup.api.auth.facade.AuthFacade
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val authFacade: AuthFacade,
) {
    @PostMapping("/login")
    fun login(
        @Valid @RequestBody request: LoginRequest,
    ): TokenResponse = authFacade.login(request)

    @PostMapping("/refresh")
    fun refresh(
        @Valid @RequestBody request: RefreshRequest,
    ): TokenResponse = authFacade.refresh(request)

    @PostMapping("/logout")
    fun logout(authentication: Authentication): ResponseEntity<Void> {
        val userId = authentication.principal.toString().toLongOrNull() ?: throw AuthInvalidTokenException()
        authFacade.logout(userId)
        return ResponseEntity.noContent().build()
    }
}
