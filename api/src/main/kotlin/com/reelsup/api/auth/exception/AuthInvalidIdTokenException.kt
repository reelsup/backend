package com.reelsup.api.auth.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class AuthInvalidIdTokenException(
    provider: String,
) : BusinessException(ErrorCode.INVALID_ID_TOKEN, "소셜 인증 토큰 검증에 실패했습니다: $provider")
