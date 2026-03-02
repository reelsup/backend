package com.reelsup.api

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["com.reelsup.api", "com.reelsup.common"])
@ConfigurationPropertiesScan
class ReelsUpApplication

@Suppress("SpreadOperator")
fun main(args: Array<String>) {
    runApplication<ReelsUpApplication>(*args)
}
