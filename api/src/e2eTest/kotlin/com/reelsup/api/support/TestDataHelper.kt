package com.reelsup.api.support

import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class TestDataHelper(
    @PersistenceContext private val entityManager: EntityManager,
) {
    @Transactional
    fun connectAllUsersInstagram() {
        entityManager
            .createNativeQuery("UPDATE users SET instagram_connected = true WHERE deleted_at IS NULL")
            .executeUpdate()
    }

    @Transactional
    fun disconnectAllUsersInstagram() {
        entityManager
            .createNativeQuery("UPDATE users SET instagram_connected = false WHERE deleted_at IS NULL")
            .executeUpdate()
    }
}
