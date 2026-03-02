package com.reelsup.api.config

import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.Configuration
import org.springframework.data.jpa.repository.config.EnableJpaAuditing

@Configuration
@EnableJpaAuditing
@EntityScan(basePackages = ["com.reelsup.common", "com.reelsup.api"])
class JpaAuditingConfig
