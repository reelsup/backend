---
paths:
  - "src/**/*.kt"
  - "**/src/main/**/*.kt"
---

# 아키텍처 규칙

## Layered Architecture

요청 흐름: `Controller → Facade → Service → Repository`

### Controller
- 요청 파라미터 검증 (`@Valid`, `@RequestParam` 등)
- Facade 호출 후 응답 반환
- 비즈니스 로직 금지 — 변환/위임만 수행
- 하나의 Controller 메서드는 하나의 Facade 메서드 호출

```kotlin
@RestController
@RequestMapping("/api/v1/users")
class UserController(
    private val userFacade: UserFacade,
) {
    @GetMapping("/{id}")
    fun getUser(@PathVariable id: Long): UserResponse {
        return userFacade.getUser(id)
    }
}
```

### Facade
- 복합 비즈니스 로직 조합 계층
- 여러 Service를 조합하여 유스케이스 구현
- **Service 간 호출은 반드시 Facade를 경유** (Service → Service 직접 호출 금지)
- 트랜잭션 경계를 결정할 수 있음 (여러 Service 조합 시)

```kotlin
@Component
class UserFacade(
    private val userService: UserService,
    private val notificationService: NotificationService,
) {
    fun registerUser(request: CreateUserRequest): UserResponse {
        val user = userService.create(request)
        notificationService.sendWelcome(user.id)
        return UserResponse.from(user)
    }
}
```

### Service
- 단일 도메인 비즈니스 로직
- **다른 Service를 직접 주입/호출 금지** — Facade를 통해서만
- Repository만 의존
- `@Transactional` 선언 위치

```kotlin
@Service
@Transactional(readOnly = true)
class UserService(
    private val userRepository: UserRepository,
) {
    @Transactional
    fun create(request: CreateUserRequest): User {
        // 단일 도메인 로직만
    }
}
```

### Repository
- Spring Data JPA 인터페이스 기본
- 복잡한 쿼리: Kotlin JDSL 또는 QueryDSL 커스텀 Repository
- Native Query 지양

## 패키지 구조

도메인 기반 패키지:

```
com.reelsup.api/
├── {domain}/
│   ├── controller/    # Controller
│   ├── facade/        # Facade
│   ├── service/       # Service
│   ├── repository/    # Repository + QueryDSL
│   ├── entity/        # JPA Entity
│   └── dto/           # Request, Response, VO
├── common/
│   ├── exception/     # GlobalExceptionHandler, ErrorCode, ProblemDetail
│   └── config/        # Spring 설정 클래스
└── config/            # Spring 설정 클래스
```

## 공통 응답 형식 (Envelope)

모든 API 응답은 `ApiResponseAdvice`에 의해 자동으로 Envelope 구조로 래핑된다.
Controller는 도메인 객체를 직접 반환하고, Advice가 자동으로 `{ success, data, error, metadata }` 형식으로 래핑한다.

- **Controller**: 기존처럼 도메인 DTO 직접 반환 (변경 없음)
- **성공 응답**: `ApiResponseAdvice`가 자동 래핑
- **에러 응답**: `GlobalExceptionHandler`가 Envelope 형식 생성
- **204 No Content**: body 없음 (Envelope 미적용)
- **Page\<T>**: pagination이 metadata로 자동 추출
- **Paginated 인터페이스**: pagination 필드가 metadata로 자동 추출

```kotlin
// Controller 코드 — 변경 없음
@GetMapping("/{id}")
fun getUser(@PathVariable id: Long): UserResponse = userFacade.getUser(id)

// 실제 응답: { "success": true, "data": { "id": 1, ... }, "metadata": { ... } }
```
