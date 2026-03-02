package com.reelsup.api.content.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class AiAnalysisFailedException(
    contentId: Long,
) : BusinessException(ErrorCode.AI_ANALYSIS_FAILED, "AI 분석에 실패했습니다: contentId=$contentId")
