package com.reelsup.api.content.service.storage

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Service

private val logger = KotlinLogging.logger {}

@Service
@Profile("!production")
class LocalStorageService : StorageService {
    override fun generatePresignedUrl(storageKey: String): String =
        "$STORAGE_BASE_URL/upload/$storageKey".also {
            logger.debug { "Local presigned URL generated: $it" }
        }

    companion object {
        private const val STORAGE_BASE_URL = "https://storage.reelsup.local"
    }
}
