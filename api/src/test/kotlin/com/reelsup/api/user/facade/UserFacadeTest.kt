package com.reelsup.api.user.facade

import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.dto.UpdateUserRequest
import com.reelsup.api.user.entity.User
import com.reelsup.api.user.service.UserService
import com.reelsup.api.user.validator.UserValidator
import com.reelsup.common.enums.AuthProvider
import com.reelsup.common.enums.UserRole
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest

class UserFacadeTest :
    BehaviorSpec({
        val userValidator = mockk<UserValidator>()
        val userService = mockk<UserService>()
        val userFacade = UserFacade(userValidator, userService)

        given("사용자 단건 조회 요청이 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                    profileImageUrl = "https://example.com/photo.jpg",
                )

            every { userService.getUser(1L) } returns user

            `when`("사용자를 조회하면") {
                val result = userFacade.getUser(1L)

                then("UserResponse로 변환되어 반환된다") {
                    result.provider shouldBe AuthProvider.GOOGLE
                    result.providerId shouldBe "google-123"
                    result.email shouldBe "test@gmail.com"
                    result.nickname shouldBe "테스트유저"
                    result.role shouldBe UserRole.USER
                }
            }
        }

        given("사용자 목록 조회 요청이 주어졌을 때") {
            val users =
                listOf(
                    User(
                        provider = AuthProvider.GOOGLE,
                        providerId = "g-1",
                        email = "a@test.com",
                        nickname = "유저A",
                    ),
                )
            val pageable = PageRequest.of(0, 20)
            every { userService.getUsers(pageable) } returns PageImpl(users, pageable, 1)

            `when`("목록을 조회하면") {
                val result = userFacade.getUsers(pageable)

                then("UserResponse 페이지로 변환되어 반환된다") {
                    result.totalElements shouldBe 1
                    result.content[0].nickname shouldBe "유저A"
                }
            }
        }

        given("사용자 생성 요청이 주어졌을 때") {
            val request =
                CreateUserRequest(
                    provider = AuthProvider.APPLE,
                    providerId = "apple-789",
                    email = "apple@test.com",
                    nickname = "애플유저",
                )
            val user =
                User(
                    provider = AuthProvider.APPLE,
                    providerId = "apple-789",
                    email = "apple@test.com",
                    nickname = "애플유저",
                )

            justRun { userValidator.validateCreateUser(request) }
            every { userService.createUser(request) } returns user

            `when`("사용자를 생성하면") {
                val result = userFacade.createUser(request)

                then("Validator 검증 후 UserResponse로 변환되어 반환된다") {
                    verify(exactly = 1) { userValidator.validateCreateUser(request) }
                    result.provider shouldBe AuthProvider.APPLE
                    result.nickname shouldBe "애플유저"
                }
            }
        }

        given("사용자 수정 요청이 주어졌을 때") {
            val request = UpdateUserRequest(nickname = "새닉네임")
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "g-update",
                    email = "update@test.com",
                    nickname = "새닉네임",
                )

            every { userService.updateUser(1L, request) } returns user

            `when`("사용자를 수정하면") {
                val result = userFacade.updateUser(1L, request)

                then("수정된 UserResponse가 반환된다") {
                    result.nickname shouldBe "새닉네임"
                }
            }
        }

        given("사용자 삭제 요청이 주어졌을 때") {
            justRun { userService.deleteUser(1L) }

            `when`("사용자를 삭제하면") {
                userFacade.deleteUser(1L)

                then("UserService.deleteUser가 호출된다") {
                    verify(exactly = 1) { userService.deleteUser(1L) }
                }
            }
        }
    })
