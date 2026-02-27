package com.reelsup.api.auth.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class AuthExpiredTokenException : BusinessException(ErrorCode.EXPIRED_TOKEN)
