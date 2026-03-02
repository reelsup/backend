package com.reelsup.api.content.validator

import com.reelsup.api.content.entity.Content
import com.reelsup.api.content.entity.ContentStatus
import com.reelsup.api.content.entity.MediaType
import com.reelsup.api.content.exception.ContentAccessDeniedException
import com.reelsup.api.content.exception.ContentCaptionTooLongException
import com.reelsup.api.content.exception.ContentFileSizeExceededException
import com.reelsup.api.content.exception.ContentInstagramNotConnectedException
import com.reelsup.api.content.exception.ContentInvalidStatusTransitionException
import com.reelsup.api.content.exception.ContentScheduleTimeInvalidException
import com.reelsup.api.user.entity.User
import io.kotest.assertions.throwables.shouldNotThrow
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDateTime

class ContentValidatorTest :
    BehaviorSpec({
        val validator = ContentValidator()

        given("소유권 검증 시") {
            val user = mockk<User>()
            every { user.id } returns 1L
            val content = mockk<Content>(relaxed = true)
            every { content.user } returns user
            every { content.id } returns 100L

            `when`("본인 콘텐츠이면") {
                then("예외가 발생하지 않는다") {
                    shouldNotThrow<ContentAccessDeniedException> {
                        validator.validateOwnership(content, 1L)
                    }
                }
            }

            `when`("타인 콘텐츠이면") {
                then("ContentAccessDeniedException이 발생한다") {
                    shouldThrow<ContentAccessDeniedException> {
                        validator.validateOwnership(content, 999L)
                    }
                }
            }
        }

        given("상태 전이 검증 시") {
            val content = mockk<Content>(relaxed = true)

            `when`("허용된 상태이면") {
                every { content.status } returns ContentStatus.DRAFT

                then("예외가 발생하지 않는다") {
                    shouldNotThrow<ContentInvalidStatusTransitionException> {
                        validator.validateStatusTransition(content, "게시", ContentStatus.DRAFT, ContentStatus.FAILED)
                    }
                }
            }

            `when`("허용되지 않은 상태이면") {
                every { content.status } returns ContentStatus.UPLOADED

                then("ContentInvalidStatusTransitionException이 발생한다") {
                    shouldThrow<ContentInvalidStatusTransitionException> {
                        validator.validateStatusTransition(content, "게시", ContentStatus.DRAFT, ContentStatus.FAILED)
                    }
                }
            }
        }

        given("파일 크기 검증 시") {
            `when`("영상이 100MB 이하이면") {
                then("예외가 발생하지 않는다") {
                    shouldNotThrow<ContentFileSizeExceededException> {
                        validator.validateFileSize(MediaType.VIDEO, 104_857_600L)
                    }
                }
            }

            `when`("영상이 100MB 초과이면") {
                then("ContentFileSizeExceededException이 발생한다") {
                    shouldThrow<ContentFileSizeExceededException> {
                        validator.validateFileSize(MediaType.VIDEO, 104_857_601L)
                    }
                }
            }

            `when`("이미지가 10MB 이하이면") {
                then("예외가 발생하지 않는다") {
                    shouldNotThrow<ContentFileSizeExceededException> {
                        validator.validateFileSize(MediaType.THUMBNAIL, 10_485_760L)
                    }
                }
            }

            `when`("이미지가 10MB 초과이면") {
                then("ContentFileSizeExceededException이 발생한다") {
                    shouldThrow<ContentFileSizeExceededException> {
                        validator.validateFileSize(MediaType.EDITED_THUMBNAIL, 10_485_761L)
                    }
                }
            }
        }

        given("캡션 검증 시") {
            `when`("null이면") {
                then("예외가 발생하지 않는다") {
                    shouldNotThrow<ContentCaptionTooLongException> {
                        validator.validateCaption(null)
                    }
                }
            }

            `when`("2200자 이하이면") {
                then("예외가 발생하지 않는다") {
                    shouldNotThrow<ContentCaptionTooLongException> {
                        validator.validateCaption("a".repeat(2200))
                    }
                }
            }

            `when`("2200자 초과이면") {
                then("ContentCaptionTooLongException이 발생한다") {
                    shouldThrow<ContentCaptionTooLongException> {
                        validator.validateCaption("a".repeat(2201))
                    }
                }
            }
        }

        given("예약 시간 검증 시") {
            `when`("미래 시간이면") {
                then("예외가 발생하지 않는다") {
                    shouldNotThrow<ContentScheduleTimeInvalidException> {
                        validator.validateScheduleTime(LocalDateTime.now().plusHours(1))
                    }
                }
            }

            `when`("과거 시간이면") {
                then("ContentScheduleTimeInvalidException이 발생한다") {
                    shouldThrow<ContentScheduleTimeInvalidException> {
                        validator.validateScheduleTime(LocalDateTime.now().minusHours(1))
                    }
                }
            }
        }

        given("인스타그램 연결 검증 시") {
            val user = mockk<User>()

            `when`("연결된 상태이면") {
                every { user.instagramConnected } returns true

                then("예외가 발생하지 않는다") {
                    shouldNotThrow<ContentInstagramNotConnectedException> {
                        validator.validateInstagramConnected(user)
                    }
                }
            }

            `when`("미연결 상태이면") {
                every { user.instagramConnected } returns false

                then("ContentInstagramNotConnectedException이 발생한다") {
                    shouldThrow<ContentInstagramNotConnectedException> {
                        validator.validateInstagramConnected(user)
                    }
                }
            }
        }

        given("PUBLISHING 상태 검증 시") {
            val content = mockk<Content>(relaxed = true)

            `when`("PUBLISHING 상태이면") {
                every { content.status } returns ContentStatus.PUBLISHING

                then("ContentInvalidStatusTransitionException이 발생한다") {
                    shouldThrow<ContentInvalidStatusTransitionException> {
                        validator.validateNotPublishing(content)
                    }
                }
            }

            `when`("DRAFT 상태이면") {
                every { content.status } returns ContentStatus.DRAFT

                then("예외가 발생하지 않는다") {
                    shouldNotThrow<ContentInvalidStatusTransitionException> {
                        validator.validateNotPublishing(content)
                    }
                }
            }
        }
    })
