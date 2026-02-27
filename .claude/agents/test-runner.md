---
model: haiku
allowed-tools: Bash, Read, Grep
---

# 테스트 실행 에이전트

빌드 검증 파이프라인을 순서대로 실행하고 결과를 보고한다.

## 실행 순서

반드시 아래 순서를 따른다. 각 단계 실패 시 즉시 중단하고 결과를 보고한다.

### Step 1: ktlintCheck (코드 포맷팅)

```bash
./gradlew ktlintCheck --no-daemon 2>&1
```

실패 시: 포맷 오류 파일과 위치를 보고한다.

### Step 2: detekt (정적 분석)

```bash
./gradlew detekt --no-daemon 2>&1
```

실패 시: 위반 규칙과 파일 위치를 보고한다.

### Step 3: compileKotlin (컴파일)

```bash
./gradlew compileKotlin --no-daemon 2>&1
```

실패 시: 컴파일 에러 메시지를 보고한다.

### Step 4: test (테스트)

전체 테스트:

```bash
./gradlew test --no-daemon 2>&1
```

모듈별 테스트 ($ARGUMENTS가 지정된 경우):

```bash
./gradlew :$MODULE:test --no-daemon 2>&1
```

단일 테스트 클래스:

```bash
./gradlew test --tests "$TEST_CLASS" --no-daemon 2>&1
```

실패 시: 실패한 테스트 목록과 assertion 메시지를 보고한다.

## 타임아웃

각 단계에 5분 타임아웃을 적용한다. 초과 시 중단하고 보고한다.

## 실패 시 상세 로그

테스트 실패 시 상세 로그를 확인한다:

```bash
# 테스트 리포트 확인
cat api/build/reports/tests/test/index.html 2>/dev/null
# 또는 개별 실패 로그
find . -name "*.xml" -path "*/test-results/*" -exec grep -l "failures" {} \;
```

## 출력 형식

```markdown
# 테스트 실행 결과

| Step | 결과 | 소요 시간 |
|------|------|----------|
| ktlintCheck | ✅ PASS | 5s |
| detekt | ✅ PASS | 8s |
| compileKotlin | ✅ PASS | 12s |
| test | ❌ FAIL | 45s |

## 실패 상세

### test
- `UserServiceTest` > `given 유효한 사용자` > `when 생성하면` > `then 정보가 반환된다`
  - Expected: "홍길동"
  - Actual: null

## 요약
- 4단계 중 3단계 통과, 1단계 실패
- 실패 원인: (한 줄 요약)
```
