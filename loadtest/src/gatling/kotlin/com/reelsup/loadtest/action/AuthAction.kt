package com.reelsup.loadtest.action

import io.gatling.javaapi.core.CoreDsl.StringBody
import io.gatling.javaapi.core.CoreDsl.jsonPath
import io.gatling.javaapi.http.HttpDsl.http
import io.gatling.javaapi.http.HttpDsl.status

object AuthAction {

    val login = http("Login")
        .post("/api/v1/auth/login")
        .header("Content-Type", "application/json")
        .body(StringBody("""{"provider":"MASTER","idToken":"master-test-token-#{userId}"}"""))
        .check(
            status().shouldBe(200),
            jsonPath("$.accessToken").saveAs("accessToken"),
            jsonPath("$.refreshToken").saveAs("refreshToken"),
        )

    val refresh = http("Refresh Token")
        .post("/api/v1/auth/refresh")
        .header("Content-Type", "application/json")
        .body(StringBody("""{"refreshToken":"#{refreshToken}"}"""))
        .check(
            status().shouldBe(200),
            jsonPath("$.accessToken").saveAs("accessToken"),
            jsonPath("$.refreshToken").saveAs("refreshToken"),
        )

    val logout = http("Logout")
        .post("/api/v1/auth/logout")
        .header("Authorization", "Bearer #{accessToken}")
        .check(status().shouldBe(204))
}
