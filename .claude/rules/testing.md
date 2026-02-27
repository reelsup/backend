---
paths:
  - "**/test/**/*.kt"
---

# 테스트 규칙

## 프레임워크
- **Kotest 6.x** (BehaviorSpec) — Kotlin 네이티브 테스트
- **MockK** — Kotlin 네이티브 목 프레임워크
- **SpringMockK** — Spring 통합 테스트에서 MockK 사용

## BehaviorSpec (Given-When-Then)

모든 테스트는 BehaviorSpec 스타일, 한글 서술:

```kotlin
class UserServiceTest : BehaviorSpec({
    val userRepository = mockk<UserRepository>()
    val userService = UserService(userRepository)

    given("유효한 사용자 생성 요청이 주어졌을 때") {
        val request = CreateUserRequest(name = "홍길동", email = "hong@test.com")
        every { userRepository.save(any()) } returns User(name = "홍길동", email = "hong@test.com")

        `when`("사용자를 생성하면") {
            val result = userService.create(request)

            then("사용자 정보가 반환된다") {
                result.name shouldBe "홍길동"
                result.email shouldBe "hong@test.com"
            }
        }
    }

    given("존재하지 않는 사용자 ID") {
        every { userRepository.findById(999L) } returns Optional.empty()

        `when`("사용자를 조회하면") {
            then("UserNotFoundException이 발생한다") {
                shouldThrow<UserNotFoundException> {
                    userService.getUser(999L)
                }
            }
        }
    }
})
```

## Assertion

Kotest 내장 matcher 사용 (JUnit assertEquals 사용 금지):

```kotlin
result shouldBe expected
result shouldNotBe null
result.shouldNotBeNull()
result shouldHaveSize 3
result.shouldContain(element)
result.shouldBeInstanceOf<UserResponse>()
exception.message shouldContain "not found"
```

## Spring 통합 테스트

ProjectConfig에 전역 등록 (권장 — 매 스펙마다 반복 불필요):

```kotlin
// src/test/kotlin/io/kotest/provided/ProjectConfig.kt
class ProjectConfig : AbstractProjectConfig() {
    override val extensions = listOf(SpringExtension)
}
```

또는 스펙별 등록:

```kotlin
@SpringBootTest
class UserIntegrationTest : BehaviorSpec({
    extensions(SpringExtension())

    given("회원가입 API") {
        `when`("유효한 요청을 보내면") {
            then("201 Created가 반환된다") {
                // 통합 테스트 로직
            }
        }
    }
})
```

- import: `io.kotest.extensions.spring.SpringExtension`
- Kotest 6.x에서 extensions-spring이 메인 저장소로 통합됨

## 테스트 종류

| 종류 | 대상 | Mock | 필수 여부 |
|------|------|------|----------|
| 단위 테스트 | Service, Facade | MockK | 필수 |
| Repository 테스트 | Repository | 실제 DB | 권장 |
| 통합 테스트 | Controller + 전체 | SpringBootTest | 권장 |

## 규칙

1. **모든 Service 메서드에 단위 테스트** — 성공 + 실패 케이스
2. 테스트 클래스: `{Class}Test : BehaviorSpec({...})`
3. given/when/then **한글 서술** — 명세서 역할
4. 테스트 간 상태 공유 금지 — 각 given 블록 독립적
5. 테스트 실행: `./gradlew test` (Docker Compose 필수 — Testcontainers 도입 전)
6. MockK `every` 설정은 given 블록 안에서
