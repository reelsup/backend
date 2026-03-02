package com.reelsup.api.auth.controller

import com.reelsup.api.auth.dto.LoginRequest
import com.reelsup.api.auth.dto.RefreshRequest
import com.reelsup.api.auth.dto.TokenResponse
import com.reelsup.api.auth.facade.AuthFacade
import com.reelsup.api.config.auth.CurrentUserId
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@Tag(name = "인증", description = "소셜 로그인, 토큰 갱신, 로그아웃")
@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val authFacade: AuthFacade,
) {
    @Operation(
        summary = "소셜 로그인",
        description =
            "소셜 IdToken 또는 Instagram authorization code를 검증하고 자체 JWT를 발급합니다. 인증 불필요.\n\n" +
                "### Provider별 credential 예시\n" +
                "```\n" +
                "GOOGLE    → Google IdToken (FE에서 Google Sign-In SDK로 발급)\n" +
                "APPLE     → Apple IdToken (FE에서 Sign in with Apple으로 발급)\n" +
                "INSTAGRAM → Instagram authorization code (OAuth redirect에서 수신)\n" +
                "MASTER    → 아무 문자열 (로컬 개발 전용, local 프로파일에서만 동작)\n" +
                "```\n\n" +
                "### 로컬 테스트\n" +
                "```json\n" +
                "{ \"provider\": \"MASTER\", \"credential\": \"master-001\" }\n" +
                "```",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "로그인 성공, 토큰 발급"),
        ApiResponse(responseCode = "400", description = "필수 필드 누락 또는 잘못된 형식 (C001)"),
        ApiResponse(responseCode = "401", description = "소셜 IdToken 검증 실패 (A003) 또는 지원하지 않는 provider (A004)"),
    )
    @PostMapping("/login")
    fun login(
        @Valid @RequestBody request: LoginRequest,
    ): TokenResponse = authFacade.login(request)

    @Operation(
        summary = "토큰 갱신",
        description =
            "refreshToken으로 새 accessToken/refreshToken 쌍을 발급합니다. 인증 불필요.\n\n" +
                "### 동작\n" +
                "1. refreshToken 유효성 검증 (서명 + 만료)\n" +
                "2. Redis에 저장된 토큰과 일치 여부 확인\n" +
                "3. 새 accessToken/refreshToken 쌍 발급\n" +
                "4. 이전 refreshToken은 즉시 무효화 (Rotation)\n\n" +
                "### 요청 예시\n" +
                "```json\n" +
                "{ \"refreshToken\": \"eyJhbGciOiJIUzI1NiIs...\" }\n" +
                "```",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "토큰 갱신 성공"),
        ApiResponse(responseCode = "401", description = "유효하지 않은 refreshToken (A001) 또는 만료된 refreshToken (A002)"),
    )
    @PostMapping("/refresh")
    fun refresh(
        @Valid @RequestBody request: RefreshRequest,
    ): TokenResponse = authFacade.refresh(request)

    @Operation(
        summary = "로그아웃",
        description =
            "서버에 저장된 refreshToken을 삭제합니다. 인증 필요.\n\n" +
                "### 동작\n" +
                "- Redis에서 해당 사용자의 refreshToken을 삭제\n" +
                "- accessToken은 만료될 때까지 유효 (stateless)\n" +
                "- 클라이언트에서 accessToken을 로컬 삭제해야 완전한 로그아웃",
    )
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "로그아웃 성공"),
        ApiResponse(responseCode = "401", description = "인증되지 않은 요청 (A005)"),
    )
    @PostMapping("/logout")
    fun logout(
        @CurrentUserId userId: Long,
    ): ResponseEntity<Void> {
        authFacade.logout(userId)
        return ResponseEntity.noContent().build()
    }
}
