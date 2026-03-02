package com.reelsup.api.content.repository

import com.reelsup.common.entity.PublishLog
import org.springframework.data.jpa.repository.JpaRepository

interface PublishLogRepository : JpaRepository<PublishLog, Long>
