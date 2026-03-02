import org.gradle.accessors.dm.LibrariesForLibs
import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    id("org.jetbrains.kotlin.plugin.jpa")
    id("org.jetbrains.kotlin.kapt")
}

val libs = the<LibrariesForLibs>()

dependencies {
    // Spring Boot BOM
    "implementation"(platform(SpringBootPlugin.BOM_COORDINATES))

    "implementation"(libs.spring.boot.starter.data.jpa)
    "implementation"(libs.spring.boot.starter.flyway)
    "runtimeOnly"(libs.flyway.database.postgresql)
    "runtimeOnly"(libs.postgresql)

    // QueryDSL (Jakarta classifier)
    "implementation"(libs.querydsl.jpa) {
        artifact {
            classifier = "jakarta"
        }
    }
    "kapt"(libs.querydsl.apt) {
        artifact {
            classifier = "jakarta"
        }
    }
    // kapt stubs에서 @EntityScan 등 Spring Boot annotation 해석 필요
    "kapt"(platform(SpringBootPlugin.BOM_COORDINATES))
    "kapt"("org.springframework.boot:spring-boot-persistence")
}

// kotlin.plugin.jpa는 내부적으로 @Entity, @MappedSuperclass, @Embeddable에 대해
// allOpen을 자동 적용하므로 별도 설정 불필요

kapt {
    correctErrorTypes = true
}
