package com.reelsup.api.user.repository

import com.reelsup.api.user.entity.User
import com.reelsup.common.enums.AuthProvider
import org.springframework.data.jpa.repository.JpaRepository

interface UserRepository : JpaRepository<User, Long> {
    fun existsByProviderAndProviderId(
        provider: AuthProvider,
        providerId: String,
    ): Boolean

    fun findByProviderAndProviderId(
        provider: AuthProvider,
        providerId: String,
    ): User?
}
