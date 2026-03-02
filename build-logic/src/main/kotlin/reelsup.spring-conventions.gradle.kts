import org.gradle.accessors.dm.LibrariesForLibs
import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    id("reelsup.kotlin-conventions")
    id("org.jetbrains.kotlin.plugin.spring")
    id("org.springframework.boot")
}

val libs = the<LibrariesForLibs>()

dependencies {
    // Spring Boot BOM (Gradle native 방식 — 빌드 성능 우수)
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))

    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.spring.boot.restclient)
    implementation(libs.kotlin.reflect)
    implementation(libs.jackson.module.kotlin)

    // Security
    implementation(libs.spring.boot.starter.security)

    // JWT
    implementation(libs.jjwt.api)
    runtimeOnly(libs.jjwt.impl)
    runtimeOnly(libs.jjwt.jackson)

    // Google Auth
    implementation(libs.google.api.client)

    // Apple JWKS
    implementation(libs.nimbus.jose.jwt)

    // Redis
    implementation(libs.spring.boot.starter.data.redis)

    // Monitoring
    implementation(libs.spring.boot.starter.actuator)
    runtimeOnly(libs.micrometer.registry.prometheus)

    // Logging
    implementation(libs.kotlin.logging)

    // SpringDoc (API 문서화)
    implementation(libs.springdoc.starter.webmvc.ui)
    implementation(libs.spring.boot.jackson2)

    // DevTools (로컬 개발 — 코드 변경 시 자동 재시작)
    developmentOnly(libs.spring.boot.devtools)

    // Test
    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.restclient.test)
    testImplementation(libs.spring.security.test)
    testImplementation(libs.kotest.extensions.spring)
    testImplementation(libs.springmockk)
}
