package com.reelsup.api.content.repository

import com.reelsup.common.entity.AiAnalysisLog
import org.springframework.data.jpa.repository.JpaRepository

interface AiAnalysisLogRepository : JpaRepository<AiAnalysisLog, Long>
