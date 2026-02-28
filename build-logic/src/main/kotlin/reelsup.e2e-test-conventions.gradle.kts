import org.gradle.accessors.dm.LibrariesForLibs
import org.gradle.api.plugins.jvm.JvmTestSuite

plugins {
    id("reelsup.spring-conventions")
    id("jvm-test-suite")
}

val libs = the<LibrariesForLibs>()

@Suppress("UnstableApiUsage")
testing {
    suites {
        register<JvmTestSuite>("e2eTest") {

            dependencies {
                // main 소스셋의 implementation 의존성 상속
                implementation(project())

                // Spring Boot BOM
                implementation(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))

                // Testcontainers
                implementation(platform(libs.testcontainers.bom))
                implementation(libs.testcontainers.postgresql)
                implementation(libs.testcontainers.junit.jupiter)
                implementation(libs.spring.boot.testcontainers)

                // WebTestClient
                implementation(libs.spring.boot.webtestclient)
                implementation(libs.spring.webflux)

                // Spring Test
                implementation(libs.spring.boot.starter.test)
                implementation(libs.spring.security.test)

                // Kotest + Spring Extension
                implementation(platform(libs.kotest.bom))
                implementation(libs.kotest.runner.junit5)
                implementation(libs.kotest.assertions.core)
                implementation(libs.kotest.extensions.spring)
            }

            targets {
                all {
                    testTask.configure {
                        shouldRunAfter(tasks.named("test"))
                    }
                }
            }
        }
    }
}

// e2eTest가 main의 implementation + runtimeOnly 의존성을 모두 상속
configurations.named("e2eTestImplementation") {
    extendsFrom(configurations.getByName("implementation"))
}
configurations.named("e2eTestRuntimeOnly") {
    extendsFrom(configurations.getByName("runtimeOnly"))
}

tasks.named("check") {
    dependsOn(testing.suites.named("e2eTest"))
}

// kapt는 e2eTest 소스셋에서 불필요 (QueryDSL은 main에서만 사용)
tasks.matching { it.name.contains("kapt") && it.name.contains("E2eTest", ignoreCase = true) }
    .configureEach { enabled = false }
