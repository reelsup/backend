package com.reelsup.api.auth.verify

import com.reelsup.api.auth.exception.AuthInvalidIdTokenException
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy
import tools.jackson.databind.annotation.JsonNaming

private val logger = KotlinLogging.logger {}

@Component
class InstagramApiClient(
    private val instagramProperties: InstagramProperties,
    restClientBuilder: RestClient.Builder,
) {
    private val restClient = restClientBuilder.build()

    fun exchangeCodeForToken(code: String): TokenResponse {
        val formData =
            LinkedMultiValueMap<String, String>().apply {
                add("client_id", instagramProperties.clientId)
                add("client_secret", instagramProperties.clientSecret)
                add("grant_type", "authorization_code")
                add("redirect_uri", instagramProperties.redirectUri)
                add("code", code)
            }

        return try {
            restClient
                .post()
                .uri(TOKEN_ENDPOINT)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(formData)
                .retrieve()
                .body(TokenResponse::class.java)
                ?: throw AuthInvalidIdTokenException("INSTAGRAM")
        } catch (e: RestClientException) {
            logger.warn { "Instagram token exchange failed: ${e.message}" }
            throw AuthInvalidIdTokenException("INSTAGRAM")
        }
    }

    fun getUserProfile(accessToken: String): UserProfile =
        try {
            restClient
                .get()
                .uri(PROFILE_ENDPOINT, accessToken)
                .retrieve()
                .body(UserProfile::class.java)
                ?: throw AuthInvalidIdTokenException("INSTAGRAM")
        } catch (e: RestClientException) {
            logger.warn { "Instagram profile fetch failed: ${e.message}" }
            throw AuthInvalidIdTokenException("INSTAGRAM")
        }

    @JsonNaming(SnakeCaseStrategy::class)
    data class TokenResponse(
        val accessToken: String,
        val userId: Long,
    )

    @JsonNaming(SnakeCaseStrategy::class)
    data class UserProfile(
        val id: String,
        val username: String,
        val name: String?,
        val profilePictureUrl: String?,
    )

    companion object {
        private const val TOKEN_ENDPOINT = "https://api.instagram.com/oauth/access_token"
        private const val PROFILE_ENDPOINT =
            "https://graph.instagram.com/me?fields=id,username,name,profile_picture_url&access_token={access_token}"
    }
}
