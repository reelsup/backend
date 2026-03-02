plugins {
    id("reelsup.spring-conventions")
    id("reelsup.jpa-conventions")
}

tasks.named<Jar>("jar") {
    enabled = false
}

dependencies {
    implementation(project(":common"))
}
