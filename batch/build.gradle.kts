plugins {
    id("reelsup.spring-conventions")
}

// batch 모듈은 아직 main class가 없으므로 bootJar 비활성화
tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    enabled = false
}

tasks.named<Jar>("jar") {
    enabled = true
}

dependencies {
    implementation(project(":common"))
}
