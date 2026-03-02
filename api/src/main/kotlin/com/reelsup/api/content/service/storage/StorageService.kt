package com.reelsup.api.content.service.storage

interface StorageService {
    fun generatePresignedUrl(storageKey: String): String
}
