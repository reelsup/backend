# Auth API 가이드

## 설계 의도

소셜 로그인 기반 인증 시스템입니다.
FE에서 소셜 SDK로 받은 IdToken(또는 Instagram의 경우 authorization code)을 백엔드에 전달하면, 백엔드가 검증 후 자체 JWT를 발급합니다.

```
[FE] 소셜 SDK로 IdToken 획득
  ↓
[FE → BE] POST /auth/login { provider, credential }
  ↓
[BE] IdToken 검증 → 사용자 생성/조회 → JWT 발급
  ↓
[FE] accessToken 저장 → 이후 API 호출에 사용
```

## 토큰 정보

| 항목 | 값 |
|------|-----|
| accessToken 만료 | 30분 |
| refreshToken 만료 | 14일 |
| 인증 헤더 | `Authorization: Bearer <accessToken>` |

## 지원 Provider

| provider | credential에 넣을 값 | 설명 |
|----------|---------------------|------|
| `GOOGLE` | Google IdToken | Google Sign-In SDK에서 반환하는 IdToken |
| `APPLE` | Apple IdToken | Apple Sign-In에서 반환하는 identityToken |
| `INSTAGRAM` | Authorization Code | Instagram OAuth에서 redirect로 받은 code |
| `MASTER` | 임의 문자열 | 로컬 개발 전용 (프로덕션에서 비활성) |

---

## 엔드포인트

### POST /api/v1/auth/login

소셜 로그인. 인증 불필요.

**Request**
```json
{
  "provider": "GOOGLE",
  "credential": "eyJhbGciOiJSUzI1NiIs..."
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| provider | string | O | `GOOGLE` / `APPLE` / `INSTAGRAM` / `MASTER` |
| credential | string | O | 소셜 IdToken 또는 Instagram authorization code |

**Response** `200 OK`
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIs...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIs...",
    "expiresIn": 1800
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123"
  }
}
```

| 필드 | 타입 | 설명 |
|------|------|------|
| data.accessToken | string | API 호출에 사용할 JWT |
| data.refreshToken | string | 토큰 갱신에 사용할 JWT |
| data.expiresIn | number | accessToken 만료까지 남은 초 (1800 = 30분) |

**에러**

| code | 상황 |
|------|------|
| A003 | 소셜 IdToken 검증 실패 (만료, 변조 등) |
| A004 | 지원하지 않는 provider |
| C001 | 필수 필드 누락, 잘못된 형식 (유효하지 않은 provider 값 포함) |

---

### POST /api/v1/auth/refresh

토큰 갱신. 인증 불필요.
accessToken이 만료되었을 때 refreshToken으로 새 토큰 쌍을 발급받습니다.

**Request**
```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiIs..."
}
```

**Response** `200 OK`
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIs...(새 토큰)",
    "refreshToken": "eyJhbGciOiJIUzI1NiIs...(새 토큰)",
    "expiresIn": 1800
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123"
  }
}
```

> refreshToken도 새로 발급됩니다. 갱신 후 반드시 새 refreshToken을 저장해야 합니다.
> 이전 refreshToken은 즉시 무효화됩니다.

**에러**

| code | 상황 |
|------|------|
| A001 | refreshToken이 유효하지 않음 (변조, 서버에 저장된 값과 불일치) |
| A002 | refreshToken 만료 (14일 초과) |

---

### POST /api/v1/auth/logout

로그아웃. **인증 필요**.

**Request**
```
POST /api/v1/auth/logout
Authorization: Bearer <accessToken>
```

Body 없음.

**Response** `204 No Content`

Body 없음.

> 서버에서 refreshToken을 삭제합니다.
> FE에서도 저장된 accessToken/refreshToken을 삭제해야 합니다.
> accessToken 자체는 만료 전까지 유효하므로 (stateless), FE 측 삭제가 중요합니다.

---

## FE 구현 가이드

### 토큰 저장

accessToken과 refreshToken을 저장합니다. 저장 위치는 FE 아키텍처에 따라 선택하세요.

| 방식 | 장점 | 단점 |
|------|------|------|
| 메모리 (변수) | XSS에 안전 | 새로고침 시 유실 |
| httpOnly Cookie | XSS에 안전 | CSRF 대응 필요, 백엔드 Set-Cookie 필요 |
| localStorage | 새로고침에도 유지 | XSS에 노출 가능 |

### 401 에러 처리 플로우

```
API 호출 → 401 응답
  ├─ error.code: "A002" (만료) → /auth/refresh 호출
  │   ├─ 성공 → 새 토큰 저장 → 원래 요청 재시도
  │   └─ 실패 → 토큰 삭제 → 로그인 페이지로 이동
  ├─ error.code: "A001" (변조) → 토큰 삭제 → 로그인 페이지로 이동
  └─ error.code: "A005" (미인증) → 로그인 페이지로 이동
```

> HTTP status만으로는 A001/A002/A005가 모두 401이라 구분이 안 됩니다.
> 반드시 응답 body의 `error.code` 필드로 분기 처리하세요.

### HTTP 인터셉터 예시 (참고용)

```typescript
async function apiCall(url: string, options: RequestInit = {}) {
  const accessToken = getAccessToken();

  const response = await fetch(url, {
    ...options,
    headers: {
      ...options.headers,
      "Content-Type": "application/json",
      ...(accessToken && { Authorization: `Bearer ${accessToken}` }),
    },
  });

  if (response.ok) {
    const body = await response.json();
    return body.data; // Envelope에서 data 추출
  }

  if (response.status === 401) {
    const body = await response.json();

    if (body.error.code === "A002") {
      // 토큰 만료 → 갱신 시도
      const refreshed = await refreshTokens();
      if (refreshed) {
        return apiCall(url, options); // 재시도
      }
    }

    // 갱신 실패 또는 A001/A005 → 로그인으로
    clearTokens();
    window.location.href = "/login";
  }

  // 기타 에러
  const body = await response.json();
  throw new ApiError(body.error);
}
```
