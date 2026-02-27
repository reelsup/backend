package com.reelsup.api.user.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class UserDuplicateProviderException(
    provider: String,
    providerId: String,
) : BusinessException(ErrorCode.USER_DUPLICATE_PROVIDER, "이미 등록된 소셜 계정입니다: $provider/$providerId")
