package com.reelsup.common.dto

data class PaginatedResult<T>(
    val data: T,
    val totalElements: Long,
    val totalPages: Int,
    val number: Int,
    val size: Int,
)
