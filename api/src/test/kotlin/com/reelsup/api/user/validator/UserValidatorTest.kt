package com.reelsup.api.user.validator

import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.exception.UserDuplicateProviderException
import com.reelsup.api.user.repository.UserRepository
import com.reelsup.common.enums.AuthProvider
import io.kotest.assertions.throwables.shouldNotThrow
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.mockk.every
import io.mockk.mockk

class UserValidatorTest :
    BehaviorSpec({
        val userRepository = mockk<UserRepository>()
        val userValidator = UserValidator(userRepository)

        given("중복되지 않은 provider/providerId가 주어졌을 때") {
            val request =
                CreateUserRequest(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                )

            every {
                userRepository.existsByProviderAndProviderId(AuthProvider.GOOGLE, "google-123")
            } returns false

            `when`("createUser 검증 시") {
                then("예외가 발생하지 않는다") {
                    shouldNotThrow<UserDuplicateProviderException> {
                        userValidator.validateCreateUser(request)
                    }
                }
            }
        }

        given("중복된 provider/providerId가 주어졌을 때") {
            val request =
                CreateUserRequest(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-duplicate",
                    email = "dup@gmail.com",
                    nickname = "중복유저",
                )

            every {
                userRepository.existsByProviderAndProviderId(AuthProvider.GOOGLE, "google-duplicate")
            } returns true

            `when`("createUser 검증 시") {
                then("UserDuplicateProviderException이 발생한다") {
                    shouldThrow<UserDuplicateProviderException> {
                        userValidator.validateCreateUser(request)
                    }
                }
            }
        }
    })
