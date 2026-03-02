package com.reelsup.api.content.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class ContentScheduleTimeInvalidException : BusinessException(ErrorCode.CONTENT_SCHEDULE_TIME_INVALID)
