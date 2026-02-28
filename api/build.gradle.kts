plugins {
    id("reelsup.spring-conventions")
    id("reelsup.jpa-conventions")
    id("reelsup.e2e-test-conventions")
}

dependencies {
    implementation(project(":common"))
}
