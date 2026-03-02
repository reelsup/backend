package com.reelsup.batch

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication(
    scanBasePackages = ["com.reelsup.batch", "com.reelsup.common"],
    excludeName = [
        "org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration",
        "org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration",
    ],
)
@EnableScheduling
class BatchApplication

@Suppress("SpreadOperator")
fun main(args: Array<String>) {
    runApplication<BatchApplication>(*args)
}
