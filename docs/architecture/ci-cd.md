# CI/CD 파이프라인

## 워크플로우 구조

```
.github/
├── actions/
│   └── setup-build/action.yml    # Composite Action (Java 21 + Gradle)
├── workflows/
│   ├── ci.yml                    # PR 검증 (→ reusable-test.yml 호출)
│   ├── reusable-test.yml         # lint / test / e2e-test 공통 파이프라인
│   ├── build-image.yml           # 이미지 빌드 + GHCR push
│   ├── deploy.yml                # 배포 (stub)
│   └── dependabot-auto-merge.yml # patch/minor 자동 merge
└── dependabot.yml                # 의존성 자동 업데이트
```

## 실행 흐름

### PR (ci.yml)
```
pull_request → reusable-test.yml
                ├── lint      (ktlintCheck + detekt)
                ├── test      (unit test)        ← lint와 병렬
                └── e2e-test  (Testcontainers)   ← test 통과 후
```

### Push / Tag (build-image.yml)
```
push → reusable-test.yml → docker-build → deploy-stub (태그만)
```

## Concurrency 전략

- **ci.yml**: PR 번호 기반 그룹 (`ci-<PR번호>`), `cancel-in-progress: true`
- **build-image.yml**: 브랜치 ref 기반 그룹, 브랜치 push는 `cancel-in-progress: true`, 태그는 `false`

## Dependabot

- **target-branch**: `develop` (Git Flow 기반)
- **그룹화**: spring / kotlin / test-dependencies / actions — 관련 의존성을 묶어 PR 수 감소
- **auto-merge**: patch/minor 업데이트는 CI 통과 후 자동 squash merge (`dependabot-auto-merge.yml`)

## 보안 원칙

- **SHA Pinning**: 모든 external action은 commit SHA로 고정
- **최소 권한**: top-level `permissions: contents: read`, `packages: write`는 docker-build job에만
- **persist-credentials: false**: push 불필요한 checkout에 적용

## 로컬 검증

### actionlint (정적 분석) — 권장

워크플로우 문법, action 입력, 표현식, permissions, shell 스크립트 등을 실행 없이 검증한다.

```bash
# 설치
brew install actionlint

# 전체 워크플로우 검증 (에러가 없으면 출력 없음)
actionlint

# 특정 파일만 검증
actionlint .github/workflows/ci.yml
```

### act (로컬 실행)

Docker 컨테이너로 워크플로우를 로컬 실행한다. reusable workflow는 지원이 제한적이므로 개별 job 단위로 테스트한다.

```bash
# 설치
brew install act

# 워크플로우 목록 확인
act -l

# lint job만 실행
act pull_request -W .github/workflows/ci.yml -j lint
```

### 검증 순서

```
actionlint (정적 분석) → act (로컬 실행) → GitHub push (최종 검증)
```
