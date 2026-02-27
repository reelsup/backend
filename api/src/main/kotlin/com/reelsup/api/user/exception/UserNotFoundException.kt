package com.reelsup.api.user.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class UserNotFoundException(
    userId: Long,
) : BusinessException(ErrorCode.USER_NOT_FOUND, "사용자를 찾을 수 없습니다: $userId")
