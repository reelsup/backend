package com.reelsup.api.auth.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class AuthInvalidTokenException : BusinessException(ErrorCode.INVALID_TOKEN)
