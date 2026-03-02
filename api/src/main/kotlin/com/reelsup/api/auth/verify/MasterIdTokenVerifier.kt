package com.reelsup.api.auth.verify

import com.reelsup.common.enums.AuthProvider
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

@Component
@Profile("local")
class MasterIdTokenVerifier : IdTokenVerifier {
    override fun supports(provider: AuthProvider): Boolean = provider == AuthProvider.MASTER

    override fun verify(credential: String): IdTokenPayload =
        IdTokenPayload(
            subject = credential,
            email = "$credential@master.local",
            name = credential,
            picture = null,
        )
}
