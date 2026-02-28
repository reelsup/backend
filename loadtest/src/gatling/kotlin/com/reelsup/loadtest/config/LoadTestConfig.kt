package com.reelsup.loadtest.config

import java.time.Duration

object LoadTestConfig {
    val baseUrl: String = System.getProperty("baseUrl", "http://localhost:8080")
    val users: Int = System.getProperty("users", "10").toInt()
    val rampDuration: Duration = Duration.ofSeconds(System.getProperty("rampDuration", "10").toLong())
    val holdDuration: Duration = Duration.ofSeconds(System.getProperty("holdDuration", "30").toLong())
    val p95Threshold: Int = System.getProperty("p95Threshold", "500").toInt()
    val p99Threshold: Int = System.getProperty("p99Threshold", "1000").toInt()
    val successRate: Double = System.getProperty("successRate", "99.0").toDouble()
}
