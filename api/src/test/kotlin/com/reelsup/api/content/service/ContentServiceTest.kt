package com.reelsup.api.content.service

import com.reelsup.api.content.exception.ContentNotFoundException
import com.reelsup.api.content.repository.ContentRepository
import com.reelsup.common.entity.Content
import com.reelsup.common.entity.User
import com.reelsup.common.enums.AuthProvider
import com.reelsup.common.enums.ContentStatus
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import java.time.LocalDateTime
import java.util.Optional

class ContentServiceTest :
    BehaviorSpec({
        val contentRepository = mockk<ContentRepository>(relaxed = true)
        val contentService = ContentService(contentRepository)

        given("Content 생성 요청이 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                )

            every { contentRepository.save(any<Content>()) } answers { firstArg<Content>() }

            `when`("콘텐츠를 생성하면") {
                val result = contentService.createContent(user, "테스트 캡션")

                then("DRAFT 상태로 생성된다") {
                    result.caption shouldBe "테스트 캡션"
                    result.status shouldBe ContentStatus.DRAFT
                    result.user shouldBe user
                }
            }

            `when`("caption 없이 생성하면") {
                val result = contentService.createContent(user, null)

                then("caption이 null인 DRAFT 상태로 생성된다") {
                    result.caption shouldBe null
                    result.status shouldBe ContentStatus.DRAFT
                }
            }
        }

        given("존재하는 Content ID가 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                )
            val content = Content(user = user, caption = "테스트")

            every { contentRepository.findById(1L) } returns Optional.of(content)

            `when`("콘텐츠를 조회하면") {
                val result = contentService.getContent(1L)

                then("콘텐츠 정보가 반환된다") {
                    result.caption shouldBe "테스트"
                    result.status shouldBe ContentStatus.DRAFT
                }
            }
        }

        given("존재하지 않는 Content ID가 주어졌을 때") {
            every { contentRepository.findById(999L) } returns Optional.empty()

            `when`("콘텐츠를 조회하면") {
                then("ContentNotFoundException이 발생한다") {
                    shouldThrow<ContentNotFoundException> {
                        contentService.getContent(999L)
                    }
                }
            }
        }

        given("콘텐츠 목록 조회 요청이 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                )
            val contents =
                listOf(
                    Content(user = user, caption = "컨텐츠1"),
                    Content(user = user, caption = "컨텐츠2"),
                )
            val pageable = PageRequest.of(0, 20)

            every { contentRepository.findByUserId(1L, pageable) } returns PageImpl(contents, pageable, 2)

            `when`("status 필터 없이 조회하면") {
                val result = contentService.getContents(1L, null, pageable)

                then("전체 목록이 반환된다") {
                    result.totalElements shouldBe 2
                    result.content[0].caption shouldBe "컨텐츠1"
                }
            }

            `when`("status 필터로 조회하면") {
                every {
                    contentRepository.findByUserIdAndStatus(1L, ContentStatus.DRAFT, pageable)
                } returns PageImpl(contents, pageable, 2)

                val result = contentService.getContents(1L, ContentStatus.DRAFT, pageable)

                then("필터된 목록이 반환된다") {
                    result.totalElements shouldBe 2
                }
            }
        }

        given("콘텐츠 수정 요청이 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                )
            val content = Content(user = user, caption = "기존 캡션")

            `when`("캡션을 변경하면") {
                val result = contentService.updateContent(content, "수정된 캡션")

                then("변경된 캡션이 반영된다") {
                    result.caption shouldBe "수정된 캡션"
                }
            }

            `when`("null로 변경하면") {
                val content2 = Content(user = user, caption = "유지할 캡션")
                val result = contentService.updateContent(content2, null)

                then("기존 캡션이 유지된다") {
                    result.caption shouldBe "유지할 캡션"
                }
            }
        }

        given("콘텐츠 삭제 요청이 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                )
            val content = Content(user = user, caption = "삭제할 콘텐츠")

            `when`("콘텐츠를 삭제하면") {
                contentService.deleteContent(content)

                then("soft delete가 수행된다") {
                    content.deletedAt shouldNotBe null
                    content.isDeleted shouldBe true
                }
            }
        }

        given("콘텐츠 게시 요청이 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                )
            val content = Content(user = user, caption = "게시할 콘텐츠")

            `when`("DB 상태 전이가 성공하면") {
                every {
                    contentRepository.updateStatusIfAllowed(
                        any(),
                        ContentStatus.PUBLISHING,
                        listOf(ContentStatus.DRAFT, ContentStatus.FAILED, ContentStatus.SCHEDULED),
                    )
                } returns 1

                val result = contentService.publishContent(content)

                then("true를 반환하고 PUBLISHING 상태가 된다") {
                    result shouldBe true
                    content.status shouldBe ContentStatus.PUBLISHING
                }
            }

            `when`("동시 요청으로 DB 상태 전이가 실패하면") {
                val content2 = Content(user = user, caption = "게시할 콘텐츠")
                every {
                    contentRepository.updateStatusIfAllowed(
                        any(),
                        ContentStatus.PUBLISHING,
                        listOf(ContentStatus.DRAFT, ContentStatus.FAILED, ContentStatus.SCHEDULED),
                    )
                } returns 0

                val result = contentService.publishContent(content2)

                then("false를 반환하고 상태가 변경되지 않는다") {
                    result shouldBe false
                    content2.status shouldBe ContentStatus.DRAFT
                }
            }
        }

        given("게시 완료 요청이 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                )
            val content = Content(user = user, caption = "게시 중 콘텐츠", status = ContentStatus.PUBLISHING)

            every { contentRepository.findById(1L) } returns Optional.of(content)

            `when`("completePublish를 호출하면") {
                contentService.completePublish(1L, "ig-media-123")

                then("UPLOADED 상태가 되고 instagramMediaId가 설정된다") {
                    content.status shouldBe ContentStatus.UPLOADED
                    content.instagramMediaId shouldBe "ig-media-123"
                    content.publishedAt shouldNotBe null
                }
            }
        }

        given("게시 실패 요청이 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                )
            val content = Content(user = user, caption = "게시 중 콘텐츠", status = ContentStatus.PUBLISHING)

            every { contentRepository.findById(2L) } returns Optional.of(content)

            `when`("failPublish를 호출하면") {
                contentService.failPublish(2L, "API 오류")

                then("FAILED 상태가 되고 failReason이 설정된다") {
                    content.status shouldBe ContentStatus.FAILED
                    content.failReason shouldBe "API 오류"
                }
            }
        }

        given("콘텐츠 예약 요청이 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                )
            val content = Content(user = user, caption = "예약할 콘텐츠")
            val scheduledTime = LocalDateTime.now().plusDays(1)

            `when`("예약하면") {
                contentService.scheduleContent(content, scheduledTime)

                then("SCHEDULED 상태가 되고 scheduledAt이 설정된다") {
                    content.status shouldBe ContentStatus.SCHEDULED
                    content.scheduledAt shouldBe scheduledTime
                }
            }
        }

        given("예약 취소 요청이 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                )
            val content =
                Content(
                    user = user,
                    caption = "예약된 콘텐츠",
                    status = ContentStatus.SCHEDULED,
                    scheduledAt = LocalDateTime.now().plusDays(1),
                )

            `when`("예약을 취소하면") {
                contentService.cancelSchedule(content)

                then("DRAFT 상태가 되고 scheduledAt이 null이 된다") {
                    content.status shouldBe ContentStatus.DRAFT
                    content.scheduledAt shouldBe null
                }
            }
        }
    })
