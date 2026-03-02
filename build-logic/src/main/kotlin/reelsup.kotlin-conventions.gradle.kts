import org.gradle.accessors.dm.LibrariesForLibs

plugins {
    kotlin("jvm")
    id("org.jlleitschuh.gradle.ktlint")
    id("io.gitlab.arturbosch.detekt")
    id("org.jetbrains.kotlinx.kover")
}

val libs = the<LibrariesForLibs>()

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
}

dependencies {
    // Kotest + MockK (모든 모듈 공통)
    testImplementation(platform(libs.kotest.bom))
    testImplementation(libs.kotest.runner.junit5)
    testImplementation(libs.kotest.assertions.core)
    testImplementation(libs.kotest.property)
    testImplementation(libs.mockk)
}

kover {
    reports {
        filters {
            excludes {
                // Entity, DTO, Config 등 커버리지 측정 불필요한 클래스 제외
                classes(
                    "*.entity.*",
                    "*.dto.*",
                    "*.config.*",
                    "*.exception.*",
                    "*Application*",
                )
                // Spring 생성 클래스 제외
                annotatedBy(
                    "org.springframework.context.annotation.Configuration",
                    "org.springframework.boot.autoconfigure.SpringBootApplication",
                )
            }
        }
    }
}

tasks.withType<Test> {
    useJUnitPlatform()

    testLogging {
        events("passed", "skipped", "failed")
        showExceptions = true
        showCauses = true
        showStackTraces = true
    }
}
