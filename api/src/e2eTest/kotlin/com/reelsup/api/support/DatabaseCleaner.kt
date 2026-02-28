package com.reelsup.api.support

import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import jakarta.persistence.Table
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class DatabaseCleaner(
    @PersistenceContext
    private val entityManager: EntityManager,
) {
    private val tableNames: List<String> by lazy {
        entityManager.metamodel.entities
            .filter { it.javaType.isAnnotationPresent(Table::class.java) }
            .mapNotNull { it.javaType.getAnnotation(Table::class.java).name }
            .filter { it.isNotBlank() }
    }

    @Transactional
    fun clean() {
        entityManager.flush()
        entityManager.createNativeQuery("SET CONSTRAINTS ALL DEFERRED").executeUpdate()
        tableNames.forEach { table ->
            entityManager.createNativeQuery("TRUNCATE TABLE $table CASCADE").executeUpdate()
        }
    }
}
