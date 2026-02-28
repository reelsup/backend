package com.reelsup.loadtest.simulation

import com.reelsup.loadtest.action.AuthAction
import com.reelsup.loadtest.config.LoadTestConfig
import io.gatling.javaapi.core.CoreDsl.StringBody
import io.gatling.javaapi.core.CoreDsl.exec
import io.gatling.javaapi.core.CoreDsl.global
import io.gatling.javaapi.core.CoreDsl.jsonPath
import io.gatling.javaapi.core.CoreDsl.rampUsers
import io.gatling.javaapi.core.CoreDsl.repeat
import io.gatling.javaapi.core.CoreDsl.scenario
import io.gatling.javaapi.core.Simulation
import io.gatling.javaapi.http.HttpDsl.http
import io.gatling.javaapi.http.HttpDsl.status
import java.util.concurrent.atomic.AtomicInteger

class UserSimulation : Simulation() {

    private val runId = System.currentTimeMillis()
    private val counter = AtomicInteger(0)

    private val userIdFeeder = generateSequence {
        mapOf("userId" to "${runId}-${counter.incrementAndGet()}")
    }.iterator()

    private val httpProtocol = http
        .baseUrl(LoadTestConfig.baseUrl)
        .acceptHeader("application/json")
        .contentTypeHeader("application/json")

    private val createUser = http("Create User")
        .post("/api/v1/users")
        .header("Authorization", "Bearer #{accessToken}")
        .body(
            StringBody(
                """
                {
                    "provider": "MASTER",
                    "providerId": "loadtest-#{userId}",
                    "email": "loadtest-#{userId}@test.com",
                    "nickname": "loadtest-user-#{userId}"
                }
                """.trimIndent(),
            ),
        )
        .check(
            status().shouldBe(201),
            jsonPath("$.id").saveAs("createdUserId"),
        )

    private val getUser = http("Get User")
        .get("/api/v1/users/#{createdUserId}")
        .header("Authorization", "Bearer #{accessToken}")
        .check(status().shouldBe(200))

    private val listUsers = http("List Users")
        .get("/api/v1/users")
        .queryParam("page", "0")
        .queryParam("size", "20")
        .header("Authorization", "Bearer #{accessToken}")
        .check(status().shouldBe(200))

    private val updateUser = http("Update User")
        .patch("/api/v1/users/#{createdUserId}")
        .header("Authorization", "Bearer #{accessToken}")
        .body(StringBody("""{"nickname":"updated-#{userId}"}"""))
        .check(status().shouldBe(200))

    private val deleteUser = http("Delete User")
        .delete("/api/v1/users/#{createdUserId}")
        .header("Authorization", "Bearer #{accessToken}")
        .check(status().shouldBe(204))

    private val crudScenario = scenario("User CRUD Flow")
        .feed(userIdFeeder)
        .exec(AuthAction.login)
        .exec(createUser)
        .exec(getUser)
        .exec(listUsers)
        .exec(updateUser)
        .exec(deleteUser)

    private val readOnlyScenario = scenario("User Read Only")
        .feed(userIdFeeder)
        .exec(AuthAction.login)
        .exec(repeat(5).on(exec(listUsers)))

    init {
        val users = LoadTestConfig.users
        val ramp = LoadTestConfig.rampDuration

        setUp(
            crudScenario.injectOpen(rampUsers(users).during(ramp)),
            readOnlyScenario.injectOpen(rampUsers(users * 2).during(ramp)),
        ).protocols(httpProtocol)
            .assertions(
                global().responseTime().percentile(95.0).lt(LoadTestConfig.p95Threshold),
                global().responseTime().percentile(99.0).lt(LoadTestConfig.p99Threshold),
                global().successfulRequests().percent().gt(LoadTestConfig.successRate),
            )
    }
}
