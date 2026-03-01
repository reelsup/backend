---
paths:
  - "**/entity/**"
  - "**/repository/**"
---

# 데이터베이스 규칙

## 기술 스택
- PostgreSQL 17 (로컬: Docker Compose, 포트 35432)
- JPA (Hibernate) + Kotlin JDSL (타입 안전 쿼리)
- 초기: `ddl-auto=update` (로컬) → 추후 Flyway 도입
- 참고: 원본 QueryDSL(`com.querydsl`)은 사실상 유지보수 중단 상태 — Kotlin JDSL 우선 사용

## BaseEntity

모든 Entity가 상속하는 기본 클래스:

```kotlin
@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0L

    @CreatedDate
    @Column(nullable = false, updatable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()
        protected set

    @LastModifiedDate
    @Column(nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now()
        protected set

    @Column
    var deletedAt: LocalDateTime? = null
        protected set
}
```

## Soft Delete

두 가지 방식 중 선택 (프로젝트 기본: `@SQLRestriction` — `deletedAt` 타임스탬프 필요):

### 방식 1: `@SoftDelete` (Hibernate 6.4+, 단순한 경우)

```kotlin
@Entity
@Table(name = "tags")
@SoftDelete  // deleted boolean 컬럼 자동 관리
class Tag(
    @Column(nullable = false)
    var name: String,
) : BaseEntity()
```

### 방식 2: `@SQLRestriction` + 수동 관리 (deletedAt 타임스탬프 필요한 경우, 프로젝트 기본)

```kotlin
@Entity
@Table(name = "users")
@SQLRestriction("deleted_at IS NULL")
class User(
    @Column(nullable = false)
    var name: String,

    @Column(nullable = false, unique = true)
    var email: String,
) : BaseEntity() {

    fun delete() {
        this.deletedAt = LocalDateTime.now()
    }

    companion object
}
```

- `@Where`는 deprecated — 사용 금지

## Entity 규칙

1. `protected constructor` 불필요 — kotlin-jpa 플러그인이 자동 생성
2. 프로퍼티: **`var` 사용 필수** (JEP 500으로 `val` 필드의 reflection 수정이 제한됨, IntelliJ 2026.1부터 경고)
3. `@Column` 명시: nullable, unique, length 등 제약조건 표현
4. 연관관계: `fetch = LAZY` 기본 (`EAGER` 사용 금지)
5. `cascade`: 부모-자식 관계에서만 사용, 무분별한 `CascadeType.ALL` 지양
6. `companion object` 선언: 팩토리 메서드 위치
7. **`data class`를 Entity로 사용 금지** — equals/hashCode 무한 순환, 프록시 생성 불가

## Repository

### Spring Data JPA (기본)

```kotlin
interface UserRepository : JpaRepository<User, Long> {
    fun findByEmail(email: String): User?
    fun existsByEmail(email: String): Boolean
}
```

### Kotlin JDSL (복잡한 쿼리, 권장)

metamodel 생성 없이 KClass/KProperty 기반 타입 안전 쿼리:

```kotlin
interface UserRepositoryCustom {
    fun search(condition: UserSearchCondition): Page<User>
}

class UserRepositoryImpl(
    private val entityManager: EntityManager,
) : UserRepositoryCustom {
    override fun search(condition: UserSearchCondition): Page<User> {
        val query = jpql {
            select(entity(User::class))
            from(entity(User::class))
            whereAnd(
                condition.name?.let { path(User::name).like("%$it%") },
                condition.email?.let { path(User::email).eq(it) },
            )
        }
        // Kotlin JDSL 실행
    }
}
```

- 단순 CRUD/조회: JPA Repository 메서드 쿼리
- 동적 조건, 복잡한 조인, 집계: Kotlin JDSL
- Native Query: 최후의 수단으로만 사용

## 인덱스

- 자주 조회되는 컬럼에 `@Index` 선언
- 복합 인덱스: `@Table(indexes = [Index(...)])` 사용
- 외래 키 컬럼은 기본적으로 인덱스 추가
