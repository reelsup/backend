package com.reelsup.api.auth.facade

import com.reelsup.api.auth.dto.LoginRequest
import com.reelsup.api.auth.dto.RefreshRequest
import com.reelsup.api.auth.dto.TokenResponse
import com.reelsup.api.auth.exception.AuthInvalidTokenException
import com.reelsup.api.auth.service.AuthService
import com.reelsup.api.auth.validator.AuthValidator
import com.reelsup.api.auth.verify.IdTokenPayload
import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.service.UserService
import com.reelsup.common.entity.User
import com.reelsup.common.enums.AuthProvider
import com.reelsup.common.enums.UserRole
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.springframework.security.core.Authentication

class AuthFacadeTest :
    BehaviorSpec({
        val authValidator = mockk<AuthValidator>()
        val authService = mockk<AuthService>()
        val userService = mockk<UserService>()

        val authFacade =
            AuthFacade(
                authValidator = authValidator,
                authService = authService,
                userService = userService,
            )

        beforeEach { clearMocks(authValidator, authService, userService) }

        given("신규 사용자의 로그인 요청이 주어졌을 때") {
            `when`("로그인하면") {
                then("유저가 생성되고 토큰이 발급된다") {
                    val request = LoginRequest(provider = AuthProvider.GOOGLE, credential = "id-token")
                    val payload =
                        IdTokenPayload(
                            subject = "google-sub-123",
                            email = "new@gmail.com",
                            name = "새유저",
                            picture = "https://example.com/photo.jpg",
                        )
                    val newUser =
                        User(
                            provider = AuthProvider.GOOGLE,
                            providerId = "google-sub-123",
                            email = "new@gmail.com",
                            nickname = "새유저",
                            profileImageUrl = "https://example.com/photo.jpg",
                            role = UserRole.USER,
                        )
                    val tokenResponse =
                        TokenResponse(accessToken = "access", refreshToken = "refresh", expiresIn = 1800L)

                    every { authValidator.validateLogin(request) } returns payload
                    every {
                        userService.findByProviderAndProviderId(AuthProvider.GOOGLE, "google-sub-123")
                    } returns null
                    every { userService.createUser(any(), any()) } returns newUser
                    every { authService.issueTokens(newUser) } returns tokenResponse

                    val result = authFacade.login(request)

                    result.accessToken shouldBe "access"
                    result.refreshToken shouldBe "refresh"
                    result.expiresIn shouldBe 1800L

                    val requestSlot = slot<CreateUserRequest>()
                    val roleSlot = slot<UserRole>()
                    verify { userService.createUser(capture(requestSlot), capture(roleSlot)) }
                    requestSlot.captured.provider shouldBe AuthProvider.GOOGLE
                    requestSlot.captured.providerId shouldBe "google-sub-123"
                    requestSlot.captured.email shouldBe "new@gmail.com"
                    requestSlot.captured.nickname shouldBe "새유저"
                    requestSlot.captured.profileImageUrl shouldBe "https://example.com/photo.jpg"
                    roleSlot.captured shouldBe UserRole.USER
                    verify { authService.issueTokens(newUser) }
                }
            }
        }

        given("기존 사용자의 로그인 요청이 주어졌을 때") {
            `when`("로그인하면") {
                then("기존 유저 정보로 토큰이 발급된다") {
                    val request = LoginRequest(provider = AuthProvider.GOOGLE, credential = "id-token")
                    val payload =
                        IdTokenPayload(
                            subject = "existing-sub",
                            email = "existing@gmail.com",
                            name = "기존유저",
                            picture = null,
                        )
                    val existingUser =
                        User(
                            provider = AuthProvider.GOOGLE,
                            providerId = "existing-sub",
                            email = "existing@gmail.com",
                            nickname = "기존유저",
                            role = UserRole.USER,
                        )
                    val tokenResponse =
                        TokenResponse(accessToken = "access-2", refreshToken = "refresh-2", expiresIn = 1800L)

                    every { authValidator.validateLogin(request) } returns payload
                    every {
                        userService.findByProviderAndProviderId(AuthProvider.GOOGLE, "existing-sub")
                    } returns existingUser
                    every { authService.issueTokens(existingUser) } returns tokenResponse

                    val result = authFacade.login(request)

                    result.accessToken shouldBe "access-2"
                    result.refreshToken shouldBe "refresh-2"
                    verify { authService.issueTokens(existingUser) }
                    verify(exactly = 0) { userService.createUser(any(), any()) }
                }
            }
        }

        given("MASTER provider의 신규 사용자 로그인 요청이 주어졌을 때") {
            `when`("로그인하면") {
                then("MASTER 역할로 유저가 생성된다") {
                    val request = LoginRequest(provider = AuthProvider.MASTER, credential = "master-cred")
                    val payload =
                        IdTokenPayload(
                            subject = "master-sub",
                            email = "master@reelsup.local",
                            name = "Master",
                            picture = null,
                        )
                    val masterUser =
                        User(
                            provider = AuthProvider.MASTER,
                            providerId = "master-sub",
                            email = "master@reelsup.local",
                            nickname = "Master",
                            role = UserRole.MASTER,
                        )
                    val tokenResponse =
                        TokenResponse(
                            accessToken = "master-access",
                            refreshToken = "master-refresh",
                            expiresIn = 1800L,
                        )

                    every { authValidator.validateLogin(request) } returns payload
                    every {
                        userService.findByProviderAndProviderId(AuthProvider.MASTER, "master-sub")
                    } returns null
                    every { userService.createUser(any(), any()) } returns masterUser
                    every { authService.issueTokens(masterUser) } returns tokenResponse

                    val result = authFacade.login(request)

                    result.accessToken shouldBe "master-access"
                    val roleSlot = slot<UserRole>()
                    verify { userService.createUser(any(), capture(roleSlot)) }
                    roleSlot.captured shouldBe UserRole.MASTER
                }
            }
        }

        given("email과 name이 없는 신규 사용자의 로그인 요청이 주어졌을 때") {
            `when`("로그인하면") {
                then("fallback 값으로 유저가 생성된다") {
                    val request = LoginRequest(provider = AuthProvider.GOOGLE, credential = "id-token")
                    val payload =
                        IdTokenPayload(
                            subject = "google-sub-456",
                            email = null,
                            name = null,
                            picture = null,
                        )
                    val newUser =
                        User(
                            provider = AuthProvider.GOOGLE,
                            providerId = "google-sub-456",
                            email = "google-sub-456@google.user",
                            nickname = "User-google-s",
                            role = UserRole.USER,
                        )
                    val tokenResponse =
                        TokenResponse(accessToken = "access", refreshToken = "refresh", expiresIn = 1800L)

                    every { authValidator.validateLogin(request) } returns payload
                    every {
                        userService.findByProviderAndProviderId(AuthProvider.GOOGLE, "google-sub-456")
                    } returns null
                    every { userService.createUser(any(), any()) } returns newUser
                    every { authService.issueTokens(newUser) } returns tokenResponse

                    authFacade.login(request)

                    val requestSlot = slot<CreateUserRequest>()
                    verify { userService.createUser(capture(requestSlot), any()) }
                    requestSlot.captured.email shouldBe "google-sub-456@google.user"
                    requestSlot.captured.nickname shouldBe "User-google-s"
                    requestSlot.captured.profileImageUrl shouldBe null
                }
            }
        }

        given("유효한 userId로 refresh 요청이 주어졌을 때") {
            `when`("토큰을 갱신하면") {
                then("새로운 토큰이 발급된다") {
                    val request = RefreshRequest(refreshToken = "valid-refresh-token")
                    val user =
                        User(
                            provider = AuthProvider.GOOGLE,
                            providerId = "google-123",
                            email = "test@gmail.com",
                            nickname = "테스트유저",
                        )
                    val tokenResponse =
                        TokenResponse(accessToken = "new-access", refreshToken = "new-refresh", expiresIn = 1800L)

                    every { authValidator.validateRefresh(request) } returns 1L
                    every { userService.findUserOrNull(1L) } returns user
                    every { authService.issueTokens(user) } returns tokenResponse

                    val result = authFacade.refresh(request)

                    result.accessToken shouldBe "new-access"
                    result.refreshToken shouldBe "new-refresh"
                    result.expiresIn shouldBe 1800L
                }
            }
        }

        given("존재하지 않는 userId로 refresh 요청이 주어졌을 때") {
            `when`("토큰을 갱신하면") {
                then("AuthInvalidTokenException이 발생한다") {
                    val request = RefreshRequest(refreshToken = "orphan-token")

                    every { authValidator.validateRefresh(request) } returns 999L
                    every { userService.findUserOrNull(999L) } returns null

                    shouldThrow<AuthInvalidTokenException> {
                        authFacade.refresh(request)
                    }
                }
            }
        }

        given("로그아웃 요청이 주어졌을 때") {
            `when`("로그아웃하면") {
                then("AuthService.logout이 호출된다") {
                    val authentication = mockk<Authentication>()

                    every { authValidator.validateLogout(authentication) } returns 1L
                    justRun { authService.logout(1L) }

                    authFacade.logout(authentication)

                    verify { authService.logout(1L) }
                }
            }
        }
    })
