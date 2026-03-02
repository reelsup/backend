package com.reelsup.api.content.entity

enum class MediaType(
    val priority: Int,
) {
    VIDEO(0),
    THUMBNAIL(1),
    EDITED_THUMBNAIL(2),
}
