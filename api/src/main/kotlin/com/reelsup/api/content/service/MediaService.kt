package com.reelsup.api.content.service

import com.reelsup.api.content.entity.Content
import com.reelsup.api.content.entity.Media
import com.reelsup.api.content.entity.MediaStatus
import com.reelsup.api.content.entity.MediaType
import com.reelsup.api.content.exception.MediaNotFoundException
import com.reelsup.api.content.repository.MediaRepository
import com.reelsup.api.content.service.storage.StorageService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

private val logger = KotlinLogging.logger {}

@Service
@Transactional(readOnly = true)
class MediaService(
    private val mediaRepository: MediaRepository,
    private val storageService: StorageService,
) {
    @Transactional
    fun createMedia(
        content: Content,
        type: MediaType,
        originalFileName: String,
        fileSize: Long,
    ): Pair<Media, String> {
        val storageKey = "${UUID.randomUUID()}/$originalFileName"
        val url = "$STORAGE_BASE_URL/$storageKey"
        val media =
            Media(
                content = content,
                type = type,
                url = url,
                originalFileName = originalFileName,
                fileSize = fileSize,
                storageKey = storageKey,
            )
        val savedMedia = mediaRepository.save(media)
        val presignedUrl = storageService.generatePresignedUrl(storageKey)
        logger.info { "Media created: ${savedMedia.id}, presignedUrl issued" }
        return savedMedia to presignedUrl
    }

    fun getMedia(
        mediaId: Long,
        contentId: Long,
    ): Media = mediaRepository.findByIdAndContentId(mediaId, contentId) ?: throw MediaNotFoundException(mediaId)

    @Transactional
    fun confirmMedia(media: Media) {
        media.confirmUpload()
        logger.info { "Media upload confirmed: ${media.id}" }
    }

    @Suppress("detekt:MaxLineLength")
    fun hasAllMediaUploaded(contentId: Long): Boolean = !mediaRepository.existsByContentIdAndStatusNot(contentId, MediaStatus.UPLOADED)

    fun getMediaByContentId(contentId: Long): List<Media> = mediaRepository.findByContentId(contentId)

    fun getMediaByContentIds(contentIds: List<Long>): Map<Long, List<Media>> =
        if (contentIds.isEmpty()) {
            emptyMap()
        } else {
            mediaRepository.findByContentIdIn(contentIds).groupBy { it.content.id }
        }

    fun getThumbnailUrl(contentId: Long): String? =
        mediaRepository
            .findByContentIdAndTypeIn(
                contentId,
                listOf(MediaType.EDITED_THUMBNAIL, MediaType.THUMBNAIL),
            ).sortedByDescending { it.type.priority }
            .firstOrNull()
            ?.url

    fun getMainMediaType(contentId: Long): MediaType? {
        val media = mediaRepository.findByContentId(contentId)
        return media.firstOrNull { it.type == MediaType.VIDEO }?.type
            ?: media.firstOrNull()?.type
    }

    companion object {
        private const val STORAGE_BASE_URL = "https://storage.reelsup.local"
    }
}
