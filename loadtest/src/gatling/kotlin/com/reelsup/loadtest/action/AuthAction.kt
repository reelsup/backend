package com.reelsup.loadtest.action

import io.gatling.javaapi.core.CoreDsl.StringBody
import io.gatling.javaapi.core.CoreDsl.jsonPath
import io.gatling.javaapi.http.HttpDsl.http
import io.gatling.javaapi.http.HttpDsl.status

object AuthAction {

    private const val HTTP_OK = 200
    private const val HTTP_NO_CONTENT = 204
    private const val CONTENT_TYPE = "Content-Type"
    private const val APPLICATION_JSON = "application/json"

    val login = http("Login")
        .post("/api/v1/auth/login")
        .header(CONTENT_TYPE, APPLICATION_JSON)
        .body(StringBody("""{"provider":"MASTER","credential":"master-test-token-#{userId}"}"""))
        .check(
            status().shouldBe(HTTP_OK),
            jsonPath("$.accessToken").saveAs("accessToken"),
            jsonPath("$.refreshToken").saveAs("refreshToken"),
        )

    val refresh = http("Refresh Token")
        .post("/api/v1/auth/refresh")
        .header(CONTENT_TYPE, APPLICATION_JSON)
        .body(StringBody("""{"refreshToken":"#{refreshToken}"}"""))
        .check(
            status().shouldBe(HTTP_OK),
            jsonPath("$.accessToken").saveAs("accessToken"),
            jsonPath("$.refreshToken").saveAs("refreshToken"),
        )

    val logout = http("Logout")
        .post("/api/v1/auth/logout")
        .header("Authorization", "Bearer #{accessToken}")
        .check(status().shouldBe(HTTP_NO_CONTENT))
}
