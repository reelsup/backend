package com.reelsup.common.exception

import org.springframework.http.ProblemDetail
import org.springframework.web.ErrorResponseException

abstract class BusinessException(
    val errorCode: ErrorCode,
    detail: String = errorCode.message,
) : ErrorResponseException(
        errorCode.httpStatus,
        ProblemDetail.forStatusAndDetail(errorCode.httpStatus, detail).apply {
            title = errorCode.title
            setProperty("code", errorCode.code)
        },
        null,
    )
