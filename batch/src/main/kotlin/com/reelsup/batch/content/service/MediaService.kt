package com.reelsup.batch.content.service

import com.reelsup.batch.content.repository.MediaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class MediaService(
    private val mediaRepository: MediaRepository,
) {
    fun getMediaUrls(contentId: Long): List<String> = mediaRepository.findByContentId(contentId).map { it.url }
}
