package com.reelsup.common.exception

import org.springframework.http.HttpStatus

enum class ErrorCode(
    val code: String,
    val title: String,
    val message: String,
    val httpStatus: HttpStatus,
) {
    // Common
    INVALID_INPUT("C001", "Invalid Input", "잘못된 입력입니다", HttpStatus.BAD_REQUEST),
    INTERNAL_ERROR("C002", "Internal Error", "서버 내부 오류", HttpStatus.INTERNAL_SERVER_ERROR),
    RESOURCE_NOT_FOUND("C003", "Resource Not Found", "리소스를 찾을 수 없습니다", HttpStatus.NOT_FOUND),
    DUPLICATE_RESOURCE("C004", "Duplicate Resource", "이미 존재하는 리소스입니다", HttpStatus.CONFLICT),

    // User
    USER_NOT_FOUND("U001", "User Not Found", "사용자를 찾을 수 없습니다", HttpStatus.NOT_FOUND),
    USER_DUPLICATE_PROVIDER("U002", "Duplicate Provider", "이미 등록된 소셜 계정입니다", HttpStatus.CONFLICT),

    // Auth
    INVALID_TOKEN("A001", "Invalid Token", "유효하지 않은 토큰입니다", HttpStatus.UNAUTHORIZED),
    EXPIRED_TOKEN("A002", "Expired Token", "만료된 토큰입니다", HttpStatus.UNAUTHORIZED),
    INVALID_ID_TOKEN("A003", "Invalid ID Token", "소셜 인증 토큰 검증에 실패했습니다", HttpStatus.UNAUTHORIZED),
    UNSUPPORTED_PROVIDER("A004", "Unsupported Provider", "지원하지 않는 인증 제공자입니다", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED("A005", "Unauthorized", "인증이 필요합니다", HttpStatus.UNAUTHORIZED),
    ACCESS_DENIED("A006", "Forbidden", "접근 권한이 없습니다", HttpStatus.FORBIDDEN),
}
