package com.reelsup.api.user.entity

import com.reelsup.common.entity.BaseEntity
import com.reelsup.common.enums.AuthProvider
import com.reelsup.common.enums.UserRole
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Table
import org.hibernate.annotations.SQLRestriction

@Entity
@Table(name = "users")
@SQLRestriction("deleted_at IS NULL")
class User(
    provider: AuthProvider,
    providerId: String,
    @Column(nullable = false, unique = true)
    var email: String,
    @Column(nullable = false, length = 100)
    var nickname: String,
    @Column(length = 512)
    var profileImageUrl: String? = null,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    var role: UserRole = UserRole.USER,
) : BaseEntity() {
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var provider: AuthProvider = provider
        private set

    @Column(nullable = false)
    var providerId: String = providerId
        private set

    @Column(nullable = false)
    var instagramConnected: Boolean = false
}
