---
paths:
  - "**/*.kt"
---

# 네이밍 컨벤션

## 패키지

lowercase, 도메인 기반:

```
com.reelsup.api.user            # api 모듈, user 도메인
com.reelsup.api.user.controller
com.reelsup.api.user.service
com.reelsup.api.user.repository
com.reelsup.api.user.entity
com.reelsup.api.user.dto
com.reelsup.api.user.facade
com.reelsup.common.domain       # common 모듈
com.reelsup.batch.job           # batch 모듈
```

## 클래스

PascalCase, 역할 접미사 포함:

| 계층 | 패턴 | 예시 |
|------|------|------|
| Controller | `{Domain}Controller` | `UserController` |
| Facade | `{Domain}Facade` | `UserFacade` |
| Service | `{Domain}Service` | `UserService` |
| Repository | `{Domain}Repository` | `UserRepository` |
| Entity | `{Domain}` (접미사 없음) | `User`, `Video` |
| DTO (Request) | `{Action}{Domain}Request` | `CreateUserRequest` |
| DTO (Response) | `{Domain}Response` | `UserResponse` |
| DTO (내부) | `{Domain}{Purpose}Dto` | `UserSearchDto` |
| Exception | `{Domain}{Condition}Exception` | `UserNotFoundException` |
| Enum | `{Domain}{Purpose}` | `UserStatus`, `ErrorCode` |
| Config | `{Purpose}Config` | `JpaConfig`, `SecurityConfig` |

## 함수

camelCase, 동사로 시작:

| 용도 | 패턴 | 예시 |
|------|------|------|
| 생성 | `create{Domain}` | `createUser()` |
| 조회 (단건) | `get{Domain}` | `getUser()` |
| 조회 (목록) | `get{Domain}s` / `search{Domain}s` | `getUsers()`, `searchUsers()` |
| 수정 | `update{Domain}` | `updateUser()` |
| 삭제 | `delete{Domain}` | `deleteUser()` |
| 존재 확인 | `existsBy{Field}` | `existsByEmail()` |
| boolean | `is{Condition}` / `has{Property}` | `isActive()`, `hasPermission()` |

## 변수

camelCase:

```kotlin
val userName: String            // 일반 변수
val userList: List<User>        // 컬렉션
val isActive: Boolean           // boolean
val userCount: Int              // 카운트
```

## 상수

UPPER_SNAKE_CASE:

```kotlin
companion object {
    private const val MAX_PAGE_SIZE = 100
    private const val DEFAULT_SORT_FIELD = "createdAt"
}
```

## 테스트 클래스

`{Class}Test`:

```kotlin
class UserServiceTest : BehaviorSpec({...})
class UserControllerTest : BehaviorSpec({...})
class UserRepositoryTest : BehaviorSpec({...})
```
