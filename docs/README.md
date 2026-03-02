# ReelsUp Backend - 문서 가이드

> 문서는 역할에 따라 3개 디렉토리로 분류됩니다.

---

## 디렉토리 구조

```
docs/
├── README.md                          # 이 파일
├── architecture/                      # 활성 아키텍처 문서 (현재 상태 반영)
│   ├── gradle.md                      #   Gradle 멀티모듈 빌드 시스템
│   ├── docker.md                      #   Docker + 로컬 개발 환경
│   ├── rules.md                       #   .claude/rules 코딩 규칙 (11개)
│   ├── observability.md               #   Logging, Health Check, Metrics
│   ├── claude-settings.md             #   .claude 설정 (settings.json, CLAUDE.md)
│   ├── testing.md                     #   테스트 아키텍처 (Unit / E2E 분리 + Testcontainers)
│   ├── ci-cd.md                       #   CI/CD 파이프라인 (GitHub Actions)
│   ├── load-testing.md                #   부하 테스트 (Gatling)
│   ├── agents.md                      #   .claude/agents 서브에이전트 (4개)
│   ├── skills.md                      #   .claude/skills 스킬 (4개)
│   └── erd.md                         #   ERD 전체 데이터 모델 (5개 테이블)
├── plan/                              # 완료된 계획 문서 (의사결정 기록)
│   ├── claude-setup-plan.md           #   초기 설계 의사결정 전체
│   ├── implementation-plan.md         #   6-Part 구현 계획 (Part 1~6 ✅)
│   └── cross-cutting-concerns-plan.md #   횡단 관심사 A~G 구현 계획 (✅)
├── spec/                              # 피처 구현 명세 (/interview로 생성)
│   └── SPEC-{feature-name}.md         #   인터뷰 기반 구현 입력 문서
├── for-fe/                            # FE API 연결 가이드
│   ├── README.md                      #   공통 규칙 + 에러 코드 전체 목록
│   ├── auth.md                        #   인증/인가 (로그인, 토큰 갱신, 로그아웃)
│   └── user.md                        #   사용자 CRUD
└── insight/                           # 리서치 참고 자료
    ├── claude-config-best-practice.md #   Claude Code 설정 best practice
    ├── gradle-best-practice.md        #   Gradle 멀티모듈 best practice
    └── skills-best-practice.md        #   Skills 작성 best practice
```

---

## 역할별 설명

### architecture/ — 현재 시스템을 설명하는 문서

실제 코드와 1:1 대응하는 활성 문서입니다. 코드 변경 시 함께 업데이트해야 합니다.

### plan/ — 왜 이렇게 만들었는지 기록하는 문서

설계 의사결정의 근거와 대안 비교가 담겨 있습니다. 구현 완료 후에는 아카이브 역할이며, 새 기능 설계 시 참고합니다.

### spec/ — 구현 전 피처 명세

`/interview` skill이 생성하는 문서입니다. 인터뷰를 통해 요구사항, API 설계, 비즈니스 규칙, 테스트 시나리오를 확정한 후 `/implement`의 입력으로 사용합니다.

### for-fe/ — FE 엔지니어를 위한 API 연결 가이드

도메인별로 API의 설계 의도, 요청/응답 스펙, 에러 처리 방법을 설명합니다. Swagger와 별개로 "이 API를 어떻게 쓰면 되는지"에 초점을 맞춘 문서입니다.

### insight/ — 외부 조사 결과를 정리한 문서

공식 문서, 커뮤니티 best practice 등을 정리한 리서치 자료입니다. rules 파일에서 `@docs/insight/...`로 참조됩니다.
