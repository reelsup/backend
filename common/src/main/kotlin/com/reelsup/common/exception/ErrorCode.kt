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

    // Content
    CONTENT_NOT_FOUND("CT001", "Content Not Found", "콘텐츠를 찾을 수 없습니다", HttpStatus.NOT_FOUND),
    CONTENT_INVALID_STATUS_TRANSITION(
        "CT002",
        "Invalid Status Transition",
        "현재 상태에서 수행할 수 없는 동작입니다",
        HttpStatus.BAD_REQUEST,
    ),
    CONTENT_INSTAGRAM_NOT_CONNECTED("CT003", "Instagram Not Connected", "인스타그램 계정 연결이 필요합니다", HttpStatus.BAD_REQUEST),
    CONTENT_FILE_SIZE_EXCEEDED("CT004", "File Size Exceeded", "파일 크기가 제한을 초과했습니다", HttpStatus.BAD_REQUEST),
    CONTENT_ACCESS_DENIED("CT005", "Content Access Denied", "본인의 콘텐츠만 접근할 수 있습니다", HttpStatus.FORBIDDEN),
    CONTENT_SCHEDULE_TIME_INVALID("CT006", "Schedule Time Invalid", "예약 시간은 현재 이후여야 합니다", HttpStatus.BAD_REQUEST),
    CONTENT_PUBLISH_FAILED("CT007", "Publish Failed", "인스타그램 게시에 실패했습니다", HttpStatus.BAD_GATEWAY),
    CONTENT_CAPTION_TOO_LONG("CT008", "Caption Too Long", "캡션은 2,200자를 초과할 수 없습니다", HttpStatus.BAD_REQUEST),
    MEDIA_NOT_FOUND("CT009", "Media Not Found", "미디어를 찾을 수 없습니다", HttpStatus.NOT_FOUND),
    MEDIA_NOT_UPLOADED("CT010", "Media Not Uploaded", "업로드가 완료되지 않은 미디어가 있습니다", HttpStatus.BAD_REQUEST),

    // AI
    AI_ANALYSIS_FAILED("AI001", "AI Analysis Failed", "AI 분석에 실패했습니다", HttpStatus.BAD_GATEWAY),
}
