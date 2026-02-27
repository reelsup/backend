---
name: api-docs
description: "Validates SpringDoc/Swagger API documentation completeness. Checks @Operation, @ApiResponse, @Schema annotations on Controller endpoints. Use when the user asks to verify API documentation."
argument-hint: "[controller name]"
allowed-tools: Read, Grep, Glob, Bash
---

# /api-docs — API 문서 검증

$ARGUMENTS가 지정되면 해당 Controller를 대상으로, 없으면 전체 Controller를 검증한다.

## 대상 파일 탐색

```bash
# 전체 Controller 파일 검색
find api/src/main -name "*Controller.kt" -type f

# $ARGUMENTS로 특정 Controller 지정 시 해당 파일만
```

## 검증 항목

### 1. 클래스 레벨

| 항목 | 어노테이션 | 필수 여부 |
|------|-----------|----------|
| API 그룹 태그 | `@Tag(name, description)` | 필수 |
| 기본 경로 | `@RequestMapping("/api/v1/...")` | 필수 |

### 2. 메서드 레벨

각 엔드포인트 메서드에 대해 확인:

| 항목 | 어노테이션 | 필수 여부 |
|------|-----------|----------|
| 요약 | `@Operation(summary)` | 필수 |
| 설명 | `@Operation(description)` | 권장 |
| 성공 응답 | `@ApiResponse(responseCode = "200")` | 필수 |
| 에러 응답 | `@ApiResponse(responseCode = "4xx")` | 권장 |

```kotlin
// 완전한 문서화 예시
@Tag(name = "사용자", description = "사용자 관리 API")
@RestController
@RequestMapping("/api/v1/users")
class UserController(
    private val userFacade: UserFacade,
) {
    @Operation(
        summary = "사용자 조회",
        description = "ID로 사용자 정보를 조회합니다",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
        ApiResponse(responseCode = "404", description = "사용자 미존재"),
    )
    @GetMapping("/{id}")
    fun getUser(@PathVariable id: Long): UserResponse {
        return userFacade.getUser(id)
    }
}
```

### 3. DTO 스키마

| 항목 | 어노테이션 | 필수 여부 |
|------|-----------|----------|
| 필드 설명 | `@Schema(description)` | 권장 |
| 예시 값 | `@Schema(example)` | 권장 |
| 필수 여부 | `@Schema(required)` | 권장 |

```kotlin
data class CreateUserRequest(
    @field:NotBlank
    @Schema(description = "사용자 이름", example = "홍길동")
    val name: String,

    @field:Email
    @Schema(description = "이메일 주소", example = "hong@example.com")
    val email: String,
)
```

## 검증 방법

```bash
# @Tag 누락 Controller 확인
grep -rL "@Tag" --include="*Controller.kt" api/src/main/ 2>/dev/null

# @Operation 누락 메서드 확인
grep -rn "@GetMapping\|@PostMapping\|@PutMapping\|@DeleteMapping\|@PatchMapping" \
    --include="*Controller.kt" api/src/main/ 2>/dev/null | \
    while read line; do
        file=$(echo "$line" | cut -d: -f1)
        linenum=$(echo "$line" | cut -d: -f2)
        prev=$((linenum - 5))
        if ! sed -n "${prev},${linenum}p" "$file" | grep -q "@Operation"; then
            echo "MISSING @Operation: $line"
        fi
    done

# @Schema 누락 DTO 필드 확인
grep -rn "val \|var " --include="*Request.kt" --include="*Response.kt" \
    api/src/main/ 2>/dev/null | grep -v "@Schema" | grep -v "companion\|override\|fun "
```

## 출력 형식

```markdown
# API 문서화 검증 결과

## 엔드포인트 문서화 상태

| Controller | 메서드 | 경로 | @Tag | @Operation | @ApiResponse | 상태 |
|-----------|--------|------|------|-----------|-------------|------|
| UserController | getUser | GET /api/v1/users/{id} | ✅ | ✅ | ✅ | 완료 |
| UserController | createUser | POST /api/v1/users | ✅ | ❌ | ❌ | 미완료 |

## DTO 스키마 상태

| DTO | 필드 수 | @Schema 적용 | 완성도 |
|-----|--------|-------------|--------|
| CreateUserRequest | 2 | 2/2 | 100% |
| UserResponse | 3 | 1/3 | 33% |

## 요약
- 엔드포인트: N개 중 M개 문서화 완료 (X%)
- DTO: N개 중 M개 스키마 완료 (X%)
- 미완료 항목: (목록)
```
