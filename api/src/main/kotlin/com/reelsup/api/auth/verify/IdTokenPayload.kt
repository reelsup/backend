package com.reelsup.api.auth.verify

data class IdTokenPayload(
    val subject: String,
    val email: String?,
    val name: String?,
    val picture: String?,
)
