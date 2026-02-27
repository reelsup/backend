package com.reelsup.api.user.service

import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.dto.UpdateUserRequest
import com.reelsup.api.user.entity.User
import com.reelsup.api.user.exception.UserDuplicateProviderException
import com.reelsup.api.user.exception.UserNotFoundException
import com.reelsup.api.user.repository.UserRepository
import com.reelsup.common.enums.AuthProvider
import com.reelsup.common.enums.UserRole
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import java.util.Optional

class UserServiceTest :
    BehaviorSpec({
        val userRepository = mockk<UserRepository>(relaxed = true)
        val userService = UserService(userRepository)

        given("유효한 사용자 생성 요청이 주어졌을 때") {
            val request =
                CreateUserRequest(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                    profileImageUrl = "https://example.com/photo.jpg",
                )

            every {
                userRepository.existsByProviderAndProviderId(AuthProvider.GOOGLE, "google-123")
            } returns false

            every { userRepository.save(any<User>()) } answers {
                firstArg<User>().apply {
                    // id는 BaseEntity에서 protected set이므로 저장 후 반환 시뮬레이션
                }
            }

            `when`("사용자를 생성하면") {
                val result = userService.createUser(request)

                then("사용자 정보가 반환된다") {
                    result.provider shouldBe AuthProvider.GOOGLE
                    result.providerId shouldBe "google-123"
                    result.email shouldBe "test@gmail.com"
                    result.nickname shouldBe "테스트유저"
                    result.profileImageUrl shouldBe "https://example.com/photo.jpg"
                    result.role shouldBe UserRole.USER
                }
            }
        }

        given("이미 등록된 소셜 계정으로 생성 요청이 주어졌을 때") {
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

            `when`("사용자를 생성하면") {
                then("UserDuplicateProviderException이 발생한다") {
                    shouldThrow<UserDuplicateProviderException> {
                        userService.createUser(request)
                    }
                }
            }
        }

        given("존재하는 사용자 ID가 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.APPLE,
                    providerId = "apple-456",
                    email = "apple@test.com",
                    nickname = "애플유저",
                )

            every { userRepository.findById(1L) } returns Optional.of(user)

            `when`("사용자를 조회하면") {
                val result = userService.getUser(1L)

                then("사용자 정보가 반환된다") {
                    result.provider shouldBe AuthProvider.APPLE
                    result.nickname shouldBe "애플유저"
                }
            }
        }

        given("존재하지 않는 사용자 ID가 주어졌을 때") {
            every { userRepository.findById(999L) } returns Optional.empty()

            `when`("사용자를 조회하면") {
                then("UserNotFoundException이 발생한다") {
                    shouldThrow<UserNotFoundException> {
                        userService.getUser(999L)
                    }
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
                    User(
                        provider = AuthProvider.APPLE,
                        providerId = "a-1",
                        email = "b@test.com",
                        nickname = "유저B",
                    ),
                )
            val pageable = PageRequest.of(0, 20)
            every { userRepository.findAll(pageable) } returns PageImpl(users, pageable, 2)

            `when`("목록을 조회하면") {
                val result = userService.getUsers(pageable)

                then("페이지 정보와 함께 사용자 목록이 반환된다") {
                    result.totalElements shouldBe 2
                    result.content[0].nickname shouldBe "유저A"
                    result.content[1].nickname shouldBe "유저B"
                }
            }
        }

        given("수정 요청이 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "g-update",
                    email = "update@test.com",
                    nickname = "기존닉네임",
                    profileImageUrl = "https://old.com/photo.jpg",
                )

            every { userRepository.findById(1L) } returns Optional.of(user)

            `when`("닉네임과 프로필 이미지를 수정하면") {
                val request =
                    UpdateUserRequest(
                        nickname = "새닉네임",
                        profileImageUrl = "https://new.com/photo.jpg",
                    )
                val result = userService.updateUser(1L, request)

                then("수정된 정보가 반환된다") {
                    result.nickname shouldBe "새닉네임"
                    result.profileImageUrl shouldBe "https://new.com/photo.jpg"
                }
            }
        }

        given("삭제 요청이 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "g-delete",
                    email = "delete@test.com",
                    nickname = "삭제유저",
                )

            every { userRepository.findById(1L) } returns Optional.of(user)

            `when`("사용자를 삭제하면") {
                userService.deleteUser(1L)

                then("soft delete가 수행된다") {
                    user.deletedAt shouldNotBe null
                    user.isDeleted shouldBe true
                }
            }
        }
    })
