# 부하 테스트 (Load Testing)

## 개요

Gatling (Kotlin DSL) 기반 부하 테스트 모듈. API 서버의 런타임 성능을 측정하고 SLO 목표를 검증한다.

## 모듈 구조

```
loadtest/
├── build.gradle.kts
└── src/gatling/kotlin/com/reelsup/loadtest/
    ├── config/
    │   └── LoadTestConfig.kt      # 시스템 프로퍼티 기반 설정
    ├── action/
    │   └── AuthAction.kt          # 공통 인증 액션
    └── simulation/
        ├── AuthSimulation.kt      # Auth API 부하 테스트
        └── UserSimulation.kt      # User CRUD 부하 테스트
```

## 설계 결정

| 결정 | 근거 |
|------|------|
| 별도 `loadtest` 모듈 | api 모듈의 `./gradlew build`에 영향 없음 |
| Convention Plugin 미적용 | 프로젝트에 1개만 존재, Spring/ktlint/detekt 불필요 |
| 외부 HTTP 호출 방식 | api 소스 의존성 없음, 실제 운영 환경과 동일한 테스트 |

## 시뮬레이션

### AuthSimulation

| 시나리오 | VU 비율 | 설명 |
|----------|---------|------|
| Login | 100% | MASTER provider 로그인 |
| Refresh | 50% | 로그인 → 토큰 갱신 |
| Logout | 25% | 로그인 → 로그아웃 |

### UserSimulation

| 시나리오 | VU 비율 | 설명 |
|----------|---------|------|
| CRUD Flow | 100% | 로그인 → 생성 → 조회 → 목록 → 수정 → 삭제 |
| Read Only | 200% | 로그인 → 목록 조회 5회 반복 |

Read가 Write보다 2배 VU — 실제 트래픽 패턴 반영.

## SLO Assertion

| 지표 | 목표 | 근거 |
|------|------|------|
| p95 응답시간 | < 500ms | application.yml SLO 버킷 |
| p99 응답시간 | < 1,000ms | application.yml SLO 버킷 |
| 성공률 | > 99% | 서비스 안정성 기준 |

## 시스템 프로퍼티

| 프로퍼티 | 기본값 | 설명 |
|----------|--------|------|
| `baseUrl` | `http://localhost:8080` | 대상 서버 URL |
| `users` | `10` | 가상 사용자 수 |
| `rampDuration` | `10` | Ramp-up 시간 (초) |
| `holdDuration` | `30` | 유지 시간 (초) |
| `p95Threshold` | `500` | p95 임계값 (ms) |
| `p99Threshold` | `1000` | p99 임계값 (ms) |
| `successRate` | `99.0` | 최소 성공률 (%) |

## 실행 방법

### 로컬 실행

```bash
# 1. 서버 실행 (별도 터미널)
cd docker && docker compose up -d && cd ..
./gradlew :api:bootRun

# 2. 전체 시뮬레이션
./gradlew :loadtest:gatlingRun

# 3. 특정 시뮬레이션
./gradlew :loadtest:gatlingRun-com.reelsup.loadtest.simulation.AuthSimulation

# 4. 파라미터 커스터마이징
./gradlew :loadtest:gatlingRun -Dusers=50 -DrampDuration=20

# 5. 리포트 확인
open loadtest/build/reports/gatling/*/index.html
```

### CI 실행

GitHub Actions → "Load Test" 워크플로우 → "Run workflow" (수동 트리거)

입력값:
- **users**: 가상 사용자 수 (기본: 10)
- **ramp-duration**: Ramp-up 시간 (기본: 10초)
- **simulation**: 시뮬레이션 클래스 (빈 값 = 전체)

리포트는 Artifact로 14일간 보관.

## 주의사항

- 서버가 `local` 프로파일로 실행 중이어야 함
- `./gradlew build`에 loadtest 컴파일이 포함되지 않음
- 부하 테스트 후 DB에 데이터가 누적됨 — 필요 시 서버 재시작 또는 DB 초기화
