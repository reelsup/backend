package com.reelsup.api.auth.verify

import com.reelsup.common.enums.AuthProvider

interface IdTokenVerifier {
    fun supports(provider: AuthProvider): Boolean

    fun verify(credential: String): IdTokenPayload
}
