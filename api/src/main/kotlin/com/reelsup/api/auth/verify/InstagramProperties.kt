package com.reelsup.api.auth.verify

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "auth.instagram")
data class InstagramProperties(
    val clientId: String,
    val clientSecret: String,
    val redirectUri: String,
)
