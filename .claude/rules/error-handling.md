---
paths:
  - "src/**/*.kt"
  - "**/src/main/**/*.kt"
---

# 에러 처리 규칙

## RFC 9457 Problem Details (Spring Framework 7 네이티브)

에러 응답은 RFC 9457 표준을 따른다. Spring Framework 7의 `ProblemDetail` 클래스를 직접 활용한다.

## 예외 클래스 네이밍

`{Domain}{Condition}Exception` 형식:

```kotlin
class UserNotFoundException(id: Long) :
    BusinessException(ErrorCode.USER_NOT_FOUND, "사용자를 찾을 수 없습니다: $id")

class EmailDuplicateException(email: String) :
    BusinessException(ErrorCode.EMAIL_DUPLICATE, "이미 사용 중인 이메일입니다: $email")
```

## 예외 계층

`ErrorResponseException`을 상속하여 ProblemDetail을 자동 생성:

```kotlin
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
    EMAIL_DUPLICATE("U002", "Email Duplicate", "이미 사용 중인 이메일입니다", HttpStatus.CONFLICT),
}
```

## GlobalExceptionHandler

`ResponseEntityExceptionHandler`를 상속하면 Spring MVC 표준 예외가 자동으로 ProblemDetail로 변환된다:

```kotlin
@RestControllerAdvice
class GlobalExceptionHandler : ResponseEntityExceptionHandler() {

    // BusinessException은 ErrorResponseException을 상속하므로
    // Spring이 자동으로 ProblemDetail 응답을 생성한다.
    // 추가 커스터마이징이 필요한 경우만 @ExceptionHandler 선언.

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(e: Exception, request: WebRequest): ProblemDetail {
        log.error("Unexpected error", e)
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "서버 내부 오류가 발생했습니다",
        ).apply {
            title = "Internal Server Error"
            setProperty("code", "C002")
        }
    }
}
```

## 응답 예시 (RFC 9457)

```json
{
  "type": "about:blank",
  "title": "User Not Found",
  "status": 404,
  "detail": "사용자를 찾을 수 없습니다: 123",
  "instance": "/api/v1/users/123",
  "code": "U001"
}
```

## 규칙

1. **checked exception 사용 금지** — 모든 예외는 `RuntimeException` 하위
2. Service에서 예외 발생, Controller에서 처리하지 않음 (GlobalExceptionHandler가 처리)
3. 예외 메시지에 디버깅 정보 포함 (ID, 이메일 등)
4. 외부 API 호출 실패: 도메인 예외로 래핑 후 throw
5. `try-catch` 남용 금지 — 예측 가능한 실패는 비즈니스 로직으로 처리
6. **커스텀 Envelope 패턴 사용 금지** — RFC 9457 ProblemDetail 표준 사용
