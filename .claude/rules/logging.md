---
paths:
  - "**/*.kt"
---

# Logging 규칙

## 로거 선언

파일 레벨에서 `kotlin-logging` 사용:

```kotlin
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}
```

- `LoggerFactory.getLogger()` 사용 금지
- `companion object` 내 선언 불필요 (파일 레벨이 기본)

## 로그 작성

```kotlin
// lazy 평가 (람다) — DEBUG 비활성 시 문자열 생성 안 됨
logger.info { "User created: ${user.id}" }
logger.debug { "Request payload: $request" }
logger.error(exception) { "Failed to process: ${order.id}" }

// 구조화된 로그 (key-value → JSON 자동 포함)
logger.atInfo()
    .addKeyValue("orderId", orderId)
    .addKeyValue("amount", amount)
    .log("Order created")
```

- 문자열 연결(`"msg" + var`) 금지 → 템플릿 리터럴 사용
- 민감 정보(비밀번호, 토큰, 개인정보) 로깅 금지

## 로그 레벨

| 레벨 | 용도 | 예시 |
|------|------|------|
| ERROR | 즉시 대응 필요한 오류 | 외부 API 장애, DB 연결 실패 |
| WARN | 주의가 필요한 상황 | 비즈니스 예외, 재시도 발생 |
| INFO | 비즈니스 이벤트 | 사용자 생성, 주문 완료 |
| DEBUG | 디버깅 상세 정보 | 쿼리 파라미터, 중간 계산값 |

## 프로파일별 설정

- `local`: Plain text, DEBUG
- `dev`/`staging`/`prod`: JSON (logstash), application.yml에서 관리
- `logback-spring.xml` 사용하지 않음 (Spring Boot 4.0 네이티브 structured logging 사용)
