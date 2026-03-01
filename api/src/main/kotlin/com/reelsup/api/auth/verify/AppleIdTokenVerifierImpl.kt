package com.reelsup.api.auth.verify

import com.nimbusds.jose.JOSEException
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.jwk.source.JWKSourceBuilder
import com.nimbusds.jose.proc.BadJOSEException
import com.nimbusds.jose.proc.DefaultJOSEObjectTypeVerifier
import com.nimbusds.jose.proc.JWSVerificationKeySelector
import com.nimbusds.jose.proc.SecurityContext
import com.nimbusds.jwt.JWTClaimNames
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier
import com.nimbusds.jwt.proc.DefaultJWTProcessor
import com.reelsup.api.auth.exception.AuthInvalidIdTokenException
import com.reelsup.common.enums.AuthProvider
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.net.URI

private val logger = KotlinLogging.logger {}

@Component
class AppleIdTokenVerifierImpl(
    @param:Value("\${auth.apple.client-id}") private val clientId: String,
) : IdTokenVerifier {
    private val jwtProcessor by lazy {
        val jwkSource =
            JWKSourceBuilder
                .create<SecurityContext>(URI(APPLE_JWKS_URI).toURL())
                .build()

        val keySelector = JWSVerificationKeySelector(JWSAlgorithm.RS256, jwkSource)

        DefaultJWTProcessor<SecurityContext>().apply {
            jwsTypeVerifier = DefaultJOSEObjectTypeVerifier.JWT
            jwsKeySelector = keySelector
            jwtClaimsSetVerifier =
                DefaultJWTClaimsVerifier(
                    JWTClaimsSet
                        .Builder()
                        .issuer(APPLE_ISSUER)
                        .audience(clientId)
                        .build(),
                    setOf(JWTClaimNames.SUBJECT, JWTClaimNames.ISSUED_AT, JWTClaimNames.EXPIRATION_TIME),
                )
        }
    }

    override fun supports(provider: AuthProvider): Boolean = provider == AuthProvider.APPLE

    companion object {
        private const val APPLE_ISSUER = "https://appleid.apple.com"
        private const val APPLE_JWKS_URI = "$APPLE_ISSUER/auth/keys"
    }

    override fun verify(credential: String): IdTokenPayload {
        val claims =
            try {
                jwtProcessor.process(credential, null)
            } catch (e: BadJOSEException) {
                logger.warn { "Apple ID Token verification failed: ${e.message}" }
                throw AuthInvalidIdTokenException("APPLE")
            } catch (e: JOSEException) {
                logger.warn { "Apple ID Token JOSE error: ${e.message}" }
                throw AuthInvalidIdTokenException("APPLE")
            }

        return IdTokenPayload(
            subject = claims.subject,
            email = claims.getStringClaim("email"),
            name = null,
            picture = null,
        )
    }
}
