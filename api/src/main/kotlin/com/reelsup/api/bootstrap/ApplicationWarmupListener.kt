package com.reelsup.api.bootstrap

import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import org.springframework.boot.availability.AvailabilityChangeEvent
import org.springframework.boot.availability.ReadinessState
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.ApplicationContext
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component

private val logger = KotlinLogging.logger {}

@Component
class ApplicationWarmupListener(
    private val applicationContext: ApplicationContext,
) {
    @PersistenceContext
    private lateinit var entityManager: EntityManager

    @EventListener(ApplicationReadyEvent::class)
    fun onApplicationReady() {
        val startTime = System.currentTimeMillis()
        logger.info { "Warmup started" }

        AvailabilityChangeEvent.publish(applicationContext, ReadinessState.REFUSING_TRAFFIC)

        try {
            warmupHibernate()

            val duration = System.currentTimeMillis() - startTime
            logger.info { "Warmup completed in ${duration}ms" }
        } finally {
            AvailabilityChangeEvent.publish(applicationContext, ReadinessState.ACCEPTING_TRAFFIC)
        }
    }

    private fun warmupHibernate() {
        logger.debug { "Warming up Hibernate..." }
        entityManager.createNativeQuery("SELECT 1").singleResult
    }
}
