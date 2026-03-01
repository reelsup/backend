package com.reelsup.api.auth.verify

import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.reelsup.api.auth.exception.AuthInvalidIdTokenException
import com.reelsup.common.enums.AuthProvider
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.io.IOException
import java.security.GeneralSecurityException

private val logger = KotlinLogging.logger {}

@Component
class GoogleIdTokenVerifierImpl(
    @param:Value("\${auth.google.client-id}") private val clientId: String,
) : IdTokenVerifier {
    private val verifier =
        GoogleIdTokenVerifier
            .Builder(NetHttpTransport(), GsonFactory.getDefaultInstance())
            .setAudience(listOf(clientId))
            .build()

    override fun supports(provider: AuthProvider): Boolean = provider == AuthProvider.GOOGLE

    override fun verify(credential: String): IdTokenPayload {
        val googleIdToken =
            try {
                verifier.verify(credential)
            } catch (e: GeneralSecurityException) {
                logger.warn { "Google ID Token verification failed: ${e.message}" }
                null
            } catch (e: IOException) {
                logger.warn { "Google ID Token verification I/O error: ${e.message}" }
                null
            } ?: throw AuthInvalidIdTokenException("GOOGLE")

        val payload = googleIdToken.payload
        return IdTokenPayload(
            subject = payload.subject,
            email = payload.email,
            name = payload["name"] as? String,
            picture = payload["picture"] as? String,
        )
    }
}
