package com.reelsup.batch.content.service

import com.reelsup.batch.content.repository.MediaRepository
import com.reelsup.common.entity.Media
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class MediaServiceTest :
    BehaviorSpec({
        isolationMode = IsolationMode.InstancePerLeaf

        val mediaRepository = mockk<MediaRepository>()
        val mediaService = MediaService(mediaRepository)

        given("미디어가 있는 콘텐츠일 때") {
            val media1 = mockk<Media>()
            val media2 = mockk<Media>()
            every { media1.url } returns "url1"
            every { media2.url } returns "url2"
            every { mediaRepository.findByContentId(100L) } returns listOf(media1, media2)

            `when`("getMediaUrls를 호출하면") {
                val result = mediaService.getMediaUrls(100L)

                then("URL 목록이 반환된다") {
                    result shouldBe listOf("url1", "url2")
                }
            }
        }

        given("미디어가 없는 콘텐츠일 때") {
            every { mediaRepository.findByContentId(200L) } returns emptyList()

            `when`("getMediaUrls를 호출하면") {
                val result = mediaService.getMediaUrls(200L)

                then("빈 목록이 반환된다") {
                    result shouldBe emptyList()
                }
            }
        }
    })
