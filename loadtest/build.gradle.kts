plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.gatling)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
}
