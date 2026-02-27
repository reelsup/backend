# .claude/agents 아키텍처

> Part 5 구현 완료 (2026.02.27)

---

## 디렉토리 구조

```
.claude/agents/
├── feature-impl.md      # 기능 구현 (TDD 사이클)
├── senior-reviewer.md   # 시니어 리뷰 (설계/품질)
├── test-runner.md       # 테스트 실행 (빌드 파이프라인)
└── impl-reviewer.md     # 구현 검증 (규칙 준수)
```

---

## 에이전트 설계 전략

### 역할 분리 원칙

| 에이전트 | 역할 | 관점 |
|---------|------|------|
| feature-impl | 기능 **구현** | 코드 작성 |
| test-runner | 빌드 **검증** | 자동화 결과 |
| impl-reviewer | 규칙 **준수** 검증 | .claude/rules 대비 일치 |
| senior-reviewer | 설계 **품질** 리뷰 | 잠재적 문제, 아키텍처 |

- `impl-reviewer`와 `senior-reviewer`는 명확히 분리: 전자는 rules 준수, 후자는 설계 판단
- `test-runner`는 자동화 가능한 검증만 담당 (사람의 판단 불필요)

### 모델 선택 근거

| 에이전트 | 모델 | 근거 |
|---------|------|------|
| feature-impl | **sonnet** | 코드 작성 + 테스트 — 속도와 품질의 균형 |
| senior-reviewer | **opus** | 설계 품질 판단 — 깊은 분석 필요 |
| test-runner | **haiku** | 명령어 실행 + 결과 수집 — 단순 작업, 빠른 응답 |
| impl-reviewer | **sonnet** | 패턴 매칭 + 검증 — 규칙 기반 판단 |

### 도구 권한 최소화

| 에이전트 | 도구 | Write/Edit | 근거 |
|---------|------|-----------|------|
| feature-impl | Read, Write, Edit, Bash, Grep, Glob, Task | ✅ | 코드 작성이 목적 |
| senior-reviewer | Read, Grep, Glob, Bash | ❌ | 읽기 전용 리뷰 |
| test-runner | Bash, Read, Grep | ❌ | 명령어 실행 + 결과 확인 + 로그 검색 |
| impl-reviewer | Read, Grep, Glob, Bash | ❌ | 읽기 전용 검증 |

---

## 에이전트별 상세

### feature-impl.md (135줄)

- **TDD 사이클**: RED → GREEN → REFACTOR
- **구현 순서**: Entity → Repository → Service → Facade → Controller
- 2026 best practice 반영:
  - RFC 9457 ProblemDetail 에러 처리
  - Kotlin JDSL (QueryDSL 대체)
  - Entity `var` 필수, `sealed interface` 기본
- 완료 후 검증: `./gradlew ktlintCheck detekt compileKotlin test`

### senior-reviewer.md (131줄)

- **심각도 분류**: CRITICAL / WARNING / INFO
- CRITICAL 체크리스트:
  - 트랜잭션 경계 (self-invocation 포함)
  - N+1 쿼리
  - 보안 취약점 (SQL Injection, XSS 등)
  - 동시성 이슈
- Spring 특화: Bean 스코프, 순환 의존성, `@Async` 전파

### test-runner.md (97줄)

- **실행 순서**: ktlintCheck → detekt → compileKotlin → test
- 각 단계 실패 시 즉시 중단
- 5분 타임아웃
- 실패 시 상세 로그 확인 (test-results XML)

### impl-reviewer.md (133줄)

- **7개 검증 항목**:
  1. Facade 패턴 (Service 간 직접 호출)
  2. RFC 9457 에러 처리
  3. Entity 규칙 (var, BaseEntity, Soft Delete)
  4. 네이밍 컨벤션
  5. 테스트 존재 여부
  6. 코딩 컨벤션 (!! 금지, sealed interface)
  7. 트랜잭션 패턴
- 자동 검증 명령어 내장 (grep 패턴)

---

## 호출 방법

```
# Task tool로 호출
Task(subagent_type="feature-impl", prompt="User 도메인 CRUD 구현")
Task(subagent_type="senior-reviewer", prompt="최근 변경사항 리뷰")
Task(subagent_type="test-runner", prompt="전체 빌드 검증")
Task(subagent_type="impl-reviewer", prompt="구현 규칙 준수 검증")
```

---

## 검증 결과

- [x] 4개 에이전트 파일 생성
- [x] YAML frontmatter 유효 (model, allowed-tools)
- [x] tools 권한이 역할에 맞게 최소화
- [x] 2026 best practice 반영 (RFC 9457, Kotlin JDSL, var 필수 등)
- [x] impl-reviewer와 senior-reviewer 역할 명확히 분리
