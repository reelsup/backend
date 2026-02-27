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

## API 에러 응답 (RFC 9457 Problem Details)

에러 응답은 Spring Framework 7 네이티브 지원 `ProblemDetail` 사용 (RFC 9457 표준):

```json
{
  "type": "https://api.reelsup.com/problems/user-not-found",
  "title": "User Not Found",
  "status": 404,
  "detail": "사용자를 찾을 수 없습니다: 123",
  "instance": "/api/v1/users/123",
  "code": "USER_NOT_FOUND"
}
```

성공 응답은 도메인 객체를 직접 반환 (HTTP 상태 코드로 성공/실패 구분):

```kotlin
// 성공: 200 OK + body
@GetMapping("/{id}")
fun getUser(@PathVariable id: Long): UserResponse = userFacade.getUser(id)

// 생성: 201 Created
@PostMapping
@ResponseStatus(HttpStatus.CREATED)
fun createUser(@Valid @RequestBody request: CreateUserRequest): UserResponse =
    userFacade.createUser(request)
```
