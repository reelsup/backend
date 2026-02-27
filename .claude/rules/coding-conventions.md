---
paths:
  - "**/*.kt"
  - "**/*.kts"
---

# Kotlin 코딩 컨벤션

## 기본 원칙
- Kotlin 공식 스타일 가이드 준수 (ktlint가 자동 검사)
- 불변성 우선: `val` 기본, `var`는 꼭 필요한 경우만
- nullable 최소화: null이 아닌 값이 보장되면 non-null 타입 사용
- **`!!` (non-null assertion) 사용 금지** — `?:`, `?.let`, `requireNotNull` 사용

## data class 활용

DTO, VO, Request, Response에 적극 활용:

```kotlin
// Request
data class CreateUserRequest(
    @field:NotBlank val name: String,
    @field:Email val email: String,
)

// Response
data class UserResponse(
    val id: Long,
    val name: String,
    val email: String,
) {
    companion object {
        fun from(user: User): UserResponse = UserResponse(
            id = user.id,
            name = user.name,
            email = user.email,
        )
    }
}
```

## 확장 함수
- 유틸성 변환/포맷팅에만 사용
- 비즈니스 로직은 확장 함수로 작성 금지
- 수신 객체 타입을 좁게 유지 (`Any.xxx()` 금지)

```kotlin
// OK: 유틸성 변환
fun LocalDateTime.toKstString(): String = this.format(KST_FORMATTER)

// BAD: 비즈니스 로직
fun User.calculateDiscount(): BigDecimal = ...  // Service에 작성
```

## 함수

- 함수 파라미터 3개 초과 시 각 줄에 하나씩 배치
- 단일 표현식 함수 활용 (간단한 경우)
- 명명된 인자 적극 활용 (boolean, 같은 타입 연속 시)

```kotlin
// 명명된 인자
userService.search(
    keyword = "검색어",
    page = 0,
    size = 20,
    includeDeleted = false,
)
```

## 컬렉션

- Java 컬렉션 대신 Kotlin 컬렉션 함수 사용 (`map`, `filter`, `groupBy` 등)
- `forEach` 대신 `for` 루프: 부수효과가 있는 반복에서
- 빈 컬렉션: `emptyList()`, `emptyMap()` 사용 (null 반환 금지)

## Scope 함수

- `apply`: 객체 초기화
- `let`: null 체크 후 변환 (`?.let { }`)
- `also`: 부수효과 (로깅 등)
- `run`, `with`: 객체 컨텍스트에서 여러 연산
- 중첩 scope 함수 지양 (최대 2단계)

## sealed interface / class

도메인 상태나 결과 타입 표현에 활용. **`sealed interface`를 기본으로 사용** (다중 구현 가능, 더 유연):

```kotlin
// 기본: sealed interface (공통 상태 불필요한 경우)
sealed interface UserStatus {
    data object Active : UserStatus
    data object Suspended : UserStatus
    data class Deleted(val reason: String) : UserStatus
}

// 예외: sealed class (공통 생성자 파라미터가 필요한 경우만)
sealed class ApiResult(val timestamp: Long = System.currentTimeMillis()) {
    data class Success(val data: Any) : ApiResult()
    data class Failure(val error: ErrorCode) : ApiResult()
}
```

- 상태 없는 서브타입: `data object` 사용 (Kotlin 1.9+)

## 상수

```kotlin
// 클래스 내부
companion object {
    private const val MAX_RETRY = 3
}

// 파일 레벨 (여러 클래스에서 공유)
private const val DEFAULT_PAGE_SIZE = 20
```

## 로깅

```kotlin
private val log = LoggerFactory.getLogger(this::class.java)
// 또는 companion object에서
companion object {
    private val log = LoggerFactory.getLogger(UserService::class.java)
}
```
