package com.reelsup.api.content.service

import com.reelsup.api.content.entity.Content
import com.reelsup.api.content.entity.Media
import com.reelsup.api.content.entity.MediaStatus
import com.reelsup.api.content.entity.MediaType
import com.reelsup.api.content.exception.MediaNotFoundException
import com.reelsup.api.content.repository.MediaRepository
import com.reelsup.api.content.service.storage.StorageService
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

class MediaServiceTest :
    BehaviorSpec({
        val mediaRepository = mockk<MediaRepository>(relaxed = true)
        val storageService = mockk<StorageService>()
        val mediaService = MediaService(mediaRepository, storageService)
        val content = mockk<Content>(relaxed = true)

        given("미디어 생성 요청이 주어졌을 때") {
            every { mediaRepository.save(any<Media>()) } answers { firstArg<Media>() }
            every { storageService.generatePresignedUrl(any()) } answers {
                "https://storage.reelsup.local/upload/${firstArg<String>()}"
            }

            `when`("미디어를 생성하면") {
                val (media, presignedUrl) =
                    mediaService.createMedia(content, MediaType.VIDEO, "test.mp4", 52_428_800L)

                then("미디어가 생성되고 presigned URL이 발급된다") {
                    media.type shouldBe MediaType.VIDEO
                    media.originalFileName shouldBe "test.mp4"
                    media.fileSize shouldBe 52_428_800L
                    media.url shouldContain "storage.reelsup.local"
                    media.storageKey shouldContain "test.mp4"
                    media.status shouldBe MediaStatus.PENDING
                    presignedUrl shouldContain "storage.reelsup.local/upload"
                    verify { storageService.generatePresignedUrl(any()) }
                }
            }
        }

        given("미디어 조회 시") {
            val media = mockk<Media>(relaxed = true)

            `when`("존재하는 미디어를 조회하면") {
                every { mediaRepository.findByIdAndContentId(1L, 100L) } returns media

                val result = mediaService.getMedia(1L, 100L)

                then("미디어가 반환된다") {
                    result shouldBe media
                }
            }

            `when`("존재하지 않는 미디어를 조회하면") {
                every { mediaRepository.findByIdAndContentId(999L, 100L) } returns null

                then("MediaNotFoundException이 발생한다") {
                    shouldThrow<MediaNotFoundException> {
                        mediaService.getMedia(999L, 100L)
                    }
                }
            }
        }

        given("미디어 업로드 확인 시") {
            `when`("confirmMedia를 호출하면") {
                val media =
                    Media(
                        content = content,
                        type = MediaType.VIDEO,
                        url = "https://storage.reelsup.local/key/test.mp4",
                        originalFileName = "test.mp4",
                        fileSize = 1000L,
                        storageKey = "key/test.mp4",
                    )

                mediaService.confirmMedia(media)

                then("미디어 상태가 UPLOADED로 변경된다") {
                    media.status shouldBe MediaStatus.UPLOADED
                }
            }
        }

        given("모든 미디어 업로드 완료 확인 시") {
            `when`("미업로드 미디어가 없으면") {
                every {
                    mediaRepository.existsByContentIdAndStatusNot(100L, MediaStatus.UPLOADED)
                } returns false

                then("true가 반환된다") {
                    mediaService.hasAllMediaUploaded(100L) shouldBe true
                }
            }

            `when`("미업로드 미디어가 있으면") {
                every {
                    mediaRepository.existsByContentIdAndStatusNot(200L, MediaStatus.UPLOADED)
                } returns true

                then("false가 반환된다") {
                    mediaService.hasAllMediaUploaded(200L) shouldBe false
                }
            }
        }

        given("콘텐츠에 미디어가 있을 때") {
            val videoMedia = mockk<Media>(relaxed = true)
            every { videoMedia.type } returns MediaType.VIDEO
            val thumbnailMedia = mockk<Media>(relaxed = true)
            every { thumbnailMedia.type } returns MediaType.THUMBNAIL

            every { mediaRepository.findByContentId(1L) } returns listOf(videoMedia, thumbnailMedia)

            `when`("미디어 목록을 조회하면") {
                val result = mediaService.getMediaByContentId(1L)

                then("전체 미디어 목록이 반환된다") {
                    result.size shouldBe 2
                }
            }
        }

        given("여러 콘텐츠의 미디어 bulk 조회 시") {
            val media1 = mockk<Media>(relaxed = true)
            every { media1.content.id } returns 1L
            val media2 = mockk<Media>(relaxed = true)
            every { media2.content.id } returns 2L

            every { mediaRepository.findByContentIdIn(listOf(1L, 2L)) } returns listOf(media1, media2)

            `when`("contentId 목록으로 조회하면") {
                val result = mediaService.getMediaByContentIds(listOf(1L, 2L))

                then("contentId별로 그룹핑된 맵이 반환된다") {
                    result.size shouldBe 2
                    result[1L]?.size shouldBe 1
                    result[2L]?.size shouldBe 1
                }
            }

            `when`("빈 목록으로 조회하면") {
                val result = mediaService.getMediaByContentIds(emptyList())

                then("빈 맵이 반환된다") {
                    result.size shouldBe 0
                }
            }
        }

        given("썸네일 URL 조회 시") {
            `when`("EDITED_THUMBNAIL과 THUMBNAIL이 모두 있으면") {
                val editedThumbnail = mockk<Media>(relaxed = true)
                every { editedThumbnail.url } returns "https://edited-thumb.jpg"
                every { editedThumbnail.type } returns MediaType.EDITED_THUMBNAIL
                val thumbnail = mockk<Media>(relaxed = true)
                every { thumbnail.url } returns "https://thumb.jpg"
                every { thumbnail.type } returns MediaType.THUMBNAIL
                every {
                    mediaRepository.findByContentIdAndTypeIn(1L, any())
                } returns listOf(thumbnail, editedThumbnail)

                val result = mediaService.getThumbnailUrl(1L)

                then("EDITED_THUMBNAIL URL이 우선 반환된다") {
                    result shouldBe "https://edited-thumb.jpg"
                }
            }

            `when`("썸네일이 없으면") {
                every {
                    mediaRepository.findByContentIdAndTypeIn(2L, any())
                } returns emptyList()

                val result = mediaService.getThumbnailUrl(2L)

                then("null이 반환된다") {
                    result.shouldBeNull()
                }
            }
        }

        given("메인 미디어 타입 조회 시") {
            `when`("VIDEO가 있으면") {
                val videoMedia = mockk<Media>(relaxed = true)
                every { videoMedia.type } returns MediaType.VIDEO
                every { mediaRepository.findByContentId(1L) } returns listOf(videoMedia)

                val result = mediaService.getMainMediaType(1L)

                then("VIDEO가 반환된다") {
                    result shouldBe MediaType.VIDEO
                }
            }

            `when`("미디어가 없으면") {
                every { mediaRepository.findByContentId(2L) } returns emptyList()

                val result = mediaService.getMainMediaType(2L)

                then("null이 반환된다") {
                    result.shouldBeNull()
                }
            }
        }
    })
