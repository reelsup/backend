package com.reelsup.common.enums

enum class MediaType(
    val priority: Int,
) {
    VIDEO(0),
    THUMBNAIL(1),
    EDITED_THUMBNAIL(2),
}
