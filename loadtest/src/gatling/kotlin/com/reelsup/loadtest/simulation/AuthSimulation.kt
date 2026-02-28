package com.reelsup.loadtest.simulation

import com.reelsup.loadtest.action.AuthAction
import com.reelsup.loadtest.config.LoadTestConfig
import io.gatling.javaapi.core.CoreDsl.global
import io.gatling.javaapi.core.CoreDsl.rampUsers
import io.gatling.javaapi.core.CoreDsl.scenario
import io.gatling.javaapi.core.Simulation
import io.gatling.javaapi.http.HttpDsl.http
import java.util.concurrent.atomic.AtomicInteger

class AuthSimulation : Simulation() {

    private val runId = System.currentTimeMillis()
    private val counter = AtomicInteger(0)

    private val userIdFeeder = generateSequence {
        mapOf("userId" to "${runId}-${counter.incrementAndGet()}")
    }.iterator()

    private val httpProtocol = http
        .baseUrl(LoadTestConfig.baseUrl)
        .acceptHeader("application/json")
        .contentTypeHeader("application/json")

    private val loginScenario = scenario("Login")
        .feed(userIdFeeder)
        .exec(AuthAction.login)

    private val refreshScenario = scenario("Refresh")
        .feed(userIdFeeder)
        .exec(AuthAction.login)
        .exec(AuthAction.refresh)

    private val logoutScenario = scenario("Logout")
        .feed(userIdFeeder)
        .exec(AuthAction.login)
        .exec(AuthAction.logout)

    init {
        val users = LoadTestConfig.users
        val ramp = LoadTestConfig.rampDuration

        setUp(
            loginScenario.injectOpen(rampUsers(users).during(ramp)),
            refreshScenario.injectOpen(rampUsers(users / 2).during(ramp)),
            logoutScenario.injectOpen(rampUsers(users / 4).during(ramp)),
        ).protocols(httpProtocol)
            .assertions(
                global().responseTime().percentile(95.0).lt(LoadTestConfig.p95Threshold),
                global().responseTime().percentile(99.0).lt(LoadTestConfig.p99Threshold),
                global().successfulRequests().percent().gt(LoadTestConfig.successRate),
            )
    }
}
