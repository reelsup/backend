---
paths:
  - "src/**/*.kt"
  - "**/src/main/**/*.kt"
---

# 에러 처리 규칙

## 공통 Envelope 응답 구조

모든 API 응답은 `ApiResponseAdvice`에 의해 자동으로 Envelope 구조로 래핑된다.
에러 응답은 `GlobalExceptionHandler`가 Envelope 형식으로 생성하며, 에러 필드 내부에 RFC 9457 ProblemDetail 필드를 포함한다.

**에러 응답 형식:**
```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "U001",
    "message": "사용자를 찾을 수 없습니다: 123",
    "type": "about:blank",
    "title": "User Not Found",
    "status": 404,
    "instance": "/api/v1/users/123"
  },
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123"
  }
}
```

## 예외 클래스 네이밍

`{Domain}{Condition}Exception` 형식:

```kotlin
class UserNotFoundException(id: Long) :
    BusinessException(ErrorCode.USER_NOT_FOUND, "사용자를 찾을 수 없습니다: $id")

class UserDuplicateProviderException(provider: String) :
    BusinessException(ErrorCode.USER_DUPLICATE_PROVIDER, "이미 등록된 소셜 계정입니다: $provider")
```

## 예외 계층

`RuntimeException`을 상속하여 비즈니스 예외를 정의:

```kotlin
abstract class BusinessException(
    val errorCode: ErrorCode,
    override val message: String = errorCode.message,
) : RuntimeException(message)

// 도메인별 예외
class UserNotFoundException(id: Long) :
    BusinessException(ErrorCode.USER_NOT_FOUND, "사용자를 찾을 수 없습니다: $id")
```

## ErrorCode enum

```kotlin
enum class ErrorCode(
    val code: String,
    val title: String,
    val message: String,
    val httpStatus: HttpStatus,
) {
    // Common
    INVALID_INPUT("C001", "Invalid Input", "잘못된 입력입니다", HttpStatus.BAD_REQUEST),
    INTERNAL_ERROR("C002", "Internal Error", "서버 내부 오류", HttpStatus.INTERNAL_SERVER_ERROR),

    // User
    USER_NOT_FOUND("U001", "User Not Found", "사용자를 찾을 수 없습니다", HttpStatus.NOT_FOUND),
    USER_DUPLICATE_PROVIDER("U002", "Duplicate Provider", "이미 등록된 소셜 계정입니다", HttpStatus.CONFLICT),
}
```

## GlobalExceptionHandler

`GlobalExceptionHandler`가 모든 예외를 잡아서 Envelope 형식의 에러 응답을 생성한다:

```kotlin
@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException::class)
    fun handleBusiness(e: BusinessException, request: WebRequest): ResponseEntity<ApiResponse<Nothing>> {
        return ApiResponse.error(e.errorCode, e.message, request)
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(e: Exception, request: WebRequest): ResponseEntity<ApiResponse<Nothing>> {
        log.error("Unexpected error", e)
        return ApiResponse.error(ErrorCode.INTERNAL_ERROR, "서버 내부 오류가 발생했습니다", request)
    }
}
```

## 규칙

1. **checked exception 사용 금지** — 모든 예외는 `RuntimeException` 하위
2. Service에서 예외 발생, Controller에서 처리하지 않음 (GlobalExceptionHandler가 처리)
3. 예외 메시지에 디버깅 정보 포함 (ID, 이메일 등)
4. 외부 API 호출 실패: 도메인 예외로 래핑 후 throw
5. `try-catch` 남용 금지 — 예측 가능한 실패는 비즈니스 로직으로 처리
6. **에러 응답도 공통 Envelope 사용** — `GlobalExceptionHandler`가 `{ success, data, error, metadata }` 형식으로 생성
