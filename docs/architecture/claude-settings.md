# .claude 설정 아키텍처

> Part 3-6 구현 완료 (2026.02.28)

---

## 디렉토리 구조

```
.claude/
├── settings.json              # hooks + permissions
├── rules/                     # 코딩 규칙 (10개, paths 스코핑)
│   ├── architecture.md        # 레이어 아키텍처, Facade 패턴
│   ├── error-handling.md      # RFC 9457 ProblemDetail
│   ├── database.md            # Entity, JPA, Kotlin JDSL
│   ├── coding-conventions.md  # Kotlin 코딩 컨벤션
│   ├── testing.md             # Kotest + MockK + SpringMockK
│   ├── naming-conventions.md  # 네이밍 규칙
│   ├── transaction-patterns.md # 트랜잭션 패턴
│   ├── git-workflow.md        # Conventional Commits
│   ├── claude-config.md       # .claude 파일 편집 규칙
│   └── gradle-config.md       # Gradle 빌드 파일 규칙
├── agents/                    # 서브에이전트 (4개)
│   ├── feature-impl.md        # 기능 구현 (sonnet)
│   ├── impl-reviewer.md       # 규칙 준수 검증 (sonnet)
│   ├── senior-reviewer.md     # 설계 리뷰 (opus)
│   └── test-runner.md         # 빌드 검증 (haiku)
└── skills/                    # 워크플로우 (4개)
    ├── implement/SKILL.md     # 기능 구현 오케스트레이터
    ├── code-review/SKILL.md   # 코드 리뷰 파이프라인
    ├── api-docs/SKILL.md      # API 문서 검증
    └── gradle-review/SKILL.md # Gradle Best Practice 검증

CLAUDE.md                      # 프로젝트 루트 메모리 (59줄)
```

---

## settings.json 상세

### hooks (PostToolUse)

Write/Edit 도구 사용 후 자동 실행되는 2개의 hook:

| 순서 | 명령 | 역할 |
|------|------|------|
| 1 | `./gradlew ktlintFormat -q` | Kotlin 코드 자동 포맷팅 |
| 2 | `./gradlew compileKotlin -q` | 컴파일 오류 즉시 감지 |

- `2>/dev/null || true`: 에러 출력 숨김 + 실패해도 Claude 작업 중단 안 됨
- `-q`: quiet 모드로 불필요한 Gradle 로그 억제

### permissions (allow)

| 권한 | 대상 | 근거 |
|------|------|------|
| `Write` | 파일 생성 | 코드 작성에 필수 |
| `Edit` | 파일 수정 | 코드 수정에 필수 |
| `Bash(./gradlew *)` | Gradle 명령 | 빌드, 테스트, 린트 |
| `Bash(docker *)` | Docker 명령 | 이미지 빌드 |
| `Bash(docker compose *)` | Docker Compose | 로컬 DB 관리 |
| `Bash(git *)` | Git 명령 | 버전 관리 |

---

## 검증 결과

- [x] `settings.json` — 유효한 JSON 구조
- [x] PostToolUse hooks 2개 — ktlintFormat + compileKotlin
- [x] permissions 6개 — Write, Edit, gradlew, docker, docker compose, git
- [x] `CLAUDE.md` 59줄 — 목표(~60줄) 달성
- [x] rules 10개 — paths 스코핑 적용
- [x] agents 4개 — model/allowed-tools 명시
- [x] skills 4개 — 공식 frontmatter만 사용
