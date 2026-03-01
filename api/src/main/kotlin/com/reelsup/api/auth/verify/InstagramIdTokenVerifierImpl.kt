package com.reelsup.api.auth.verify

import com.reelsup.common.enums.AuthProvider
import org.springframework.stereotype.Component

@Component
class InstagramIdTokenVerifierImpl(
    private val instagramApiClient: InstagramApiClient,
) : IdTokenVerifier {
    override fun supports(provider: AuthProvider): Boolean = provider == AuthProvider.INSTAGRAM

    override fun verify(credential: String): IdTokenPayload {
        val token = instagramApiClient.exchangeCodeForToken(credential)
        val profile = instagramApiClient.getUserProfile(token.accessToken)
        return IdTokenPayload(
            subject = profile.id,
            email = null,
            name = profile.name ?: profile.username,
            picture = profile.profilePictureUrl,
        )
    }
}
