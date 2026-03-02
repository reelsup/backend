import org.gradle.accessors.dm.LibrariesForLibs

plugins {
    id("reelsup.kotlin-conventions")
    id("org.jetbrains.kotlin.plugin.jpa")
    id("org.jetbrains.kotlin.kapt")
}

val libs = the<LibrariesForLibs>()

dependencies {
    val springBootVersion =
        libs.versions.spring.boot
            .get()
    implementation(platform("org.springframework.boot:spring-boot-dependencies:$springBootVersion"))
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-web")

    // Swagger Annotations (API 문서화용)
    compileOnly(libs.swagger.annotations)

    // QueryDSL — BaseEntity에서 Q 클래스 생성 필요
    implementation(libs.querydsl.jpa) {
        artifact {
            classifier = "jakarta"
        }
    }
    kapt(libs.querydsl.apt) {
        artifact {
            classifier = "jakarta"
        }
    }
}
