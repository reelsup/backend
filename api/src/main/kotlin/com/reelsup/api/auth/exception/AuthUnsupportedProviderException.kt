package com.reelsup.api.auth.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class AuthUnsupportedProviderException(
    provider: String,
) : BusinessException(ErrorCode.UNSUPPORTED_PROVIDER, "지원하지 않는 인증 제공자입니다: $provider")
