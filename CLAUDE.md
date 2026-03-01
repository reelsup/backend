# ReelsUp Backend

## 기술 스택
- Kotlin + Spring Boot 4.0.x (Spring Framework 7)
- JPA + Kotlin JDSL (타입 안전 쿼리) — 현재 빌드에는 QueryDSL 설정 존재, JDSL 마이그레이션 예정
- PostgreSQL 17 (로컬: Docker Compose, 포트 35432)
- Gradle (Kotlin DSL) + Version Catalog + Convention Plugins
- JDK 21 (Gradle Toolchain)
- Kotest 6.x (BehaviorSpec) + MockK
- ktlint + detekt
- SpringDoc OpenAPI 3

## 프로젝트 구조

멀티모듈 (역할 기반 분리):
- `api/` — REST API 서버 (Spring Boot 메인 모듈)
- `batch/` — 배치 처리 (bootJar 비활성화)
- `common/` — 공유 도메인/유틸 (배포 대상 아님)
- `build-logic/` — Convention Plugins (reelsup.kotlin-conventions, reelsup.spring-conventions, reelsup.jpa-conventions)
- `docker/` — Dockerfile + compose.yml + secrets
- `infra/` — Terraform + K8s (Kustomize) — 향후 구성
- `docs/` — 아키텍처 문서

## 필수 강제 규칙
1. 코드 수정 후: `./gradlew ktlintCheck detekt compileKotlin`
2. 테스트 포함 검증: `./gradlew build`
3. 커밋 전 변경 사항 3문단 요약 필수
4. Service 간 직접 호출 금지 — Facade 패턴 사용
5. `!!` (non-null assertion) 사용 금지

## 로컬 개발
```bash
# 최초 1회: 시크릿 파일 생성
echo "reelsup" > docker/secrets/db_password.txt

# DB 실행 (PostgreSQL 35432, Redis 36379)
cd docker && docker compose up -d && cd ..

# 빌드 + 테스트
./gradlew build

# API 서버 실행
./gradlew :api:bootRun

# DB 종료
cd docker && docker compose down && cd ..
```

## Secret 관리
- 로컬: `docker/secrets/db_password.txt` → Docker Compose secrets → `/run/secrets/`
- Spring Boot: `optional:configtree:/run/secrets/` → `${db_password}` 프로퍼티 자동 매핑
- 프로덕션: K8s External Secrets → 동일한 `/run/secrets/` 경로

## 문제 해결
- 빌드 에러: `./gradlew clean build --stacktrace`
- 테스트 실패: `./gradlew :api:test --tests "패키지.클래스"`
- DB 관련: `docker compose -f docker/compose.yml logs postgres`
- 테스트 시 DB 필요: `docker compose up -d` 필수 (Testcontainers 도입 전)
- 포트 충돌: PostgreSQL 35432, Redis 36379 사용 (`docker/.env.example` 참조)
