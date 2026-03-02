# FE API 연결 가이드

> 처음 합류하는 FE 엔지니어를 위한 API 연결 가이드입니다.
> 각 도메인별 상세 가이드는 아래 링크를 참고하세요.

## Base URL

| 환경 | URL |
|------|-----|
| 로컬 | `http://localhost:8080` |
| dev | TBD |
| staging | TBD |
| prod | TBD |

## 공통 규칙

### 요청 헤더

모든 API 요청에 필요한 헤더입니다.

| 헤더 | 값 | 필수 | 설명 |
|------|-----|------|------|
| `Content-Type` | `application/json` | O (body가 있는 요청) | JSON 요청 body 전송 시 필수 |
| `Authorization` | `Bearer <accessToken>` | O (인증 필요 API) | JWT 인증 토큰 |

**인증 불필요 경로** — 아래 경로는 `Authorization` 헤더 없이 호출 가능합니다:
- `POST /api/v1/auth/login` — 소셜 로그인
- `POST /api/v1/auth/refresh` — 토큰 갱신

그 외 모든 경로는 JWT 인증이 필수입니다. 상세 인증 플로우는 [Auth 가이드](./auth.md)를 참고하세요.

### CORS

백엔드에서 CORS를 허용하므로, FE에서 **프록시 없이 직접 호출**할 수 있습니다.

| 항목 | 설정 |
|------|------|
| 허용 Origin | `http://localhost:3000`, `http://localhost:5173` (로컬) |
| 허용 Method | `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS` |
| 허용 Header | `Authorization`, `Content-Type`, `X-Request-ID` |
| Credentials | 허용 (`withCredentials: true` 가능) |
| Preflight 캐시 | 3600초 (1시간) |

> dev/staging/prod 환경의 CORS origin은 배포 시 환경 변수(`cors.allowed-origins`)로 설정됩니다.

**FE 설정 예시 (Axios):**
```typescript
const api = axios.create({
  baseURL: 'http://localhost:8080',
  headers: { 'Content-Type': 'application/json' },
  withCredentials: true,
});

// 인증 인터셉터
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});
```

### 공통 응답 형식

모든 API 응답은 동일한 Envelope 구조로 반환됩니다.

```
Content-Type: application/json
```

**성공 응답:**
```json
{
  "success": true,
  "data": { ... },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123"
  }
}
```

**페이지네이션 응답:**
```json
{
  "success": true,
  "data": [ ... ],
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123",
    "pagination": {
      "totalElements": 42,
      "totalPages": 3,
      "number": 0,
      "size": 20
    }
  }
}
```

**에러 응답:**
```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "A002",
    "message": "만료된 토큰입니다",
    "type": "about:blank",
    "title": "Expired Token",
    "status": 401,
    "instance": "/api/v1/auth/refresh"
  },
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123"
  }
}
```

**204 No Content:** body 없음

- `success`: 성공 여부 (boolean)
- `data`: 응답 데이터 (성공 시), 에러 시 null
- `error.code`: 에러 구분 코드 (FE에서 분기 처리에 사용)
- `error.message`: 사용자에게 보여줄 수 있는 한글 메시지
- `error.status`: HTTP 상태 코드
- `metadata.requestId`: 요청 추적 ID (디버깅용)
- `metadata.pagination`: 페이지네이션 정보 (목록 조회 시)

### 에러 코드 전체 목록

| code | title | 메시지 | HTTP | 설명 |
|------|-------|--------|------|------|
| **Auth** |
| A001 | Invalid Token | 유효하지 않은 토큰입니다 | 401 | JWT 서명 불일치, 형식 오류 |
| A002 | Expired Token | 만료된 토큰입니다 | 401 | accessToken/refreshToken 만료 |
| A003 | Invalid ID Token | 소셜 인증 토큰 검증에 실패했습니다 | 401 | 소셜 IdToken이 유효하지 않음 |
| A004 | Unsupported Provider | 지원하지 않는 인증 제공자입니다 | 400 | provider 값이 잘못됨 |
| A005 | Unauthorized | 인증이 필요합니다 | 401 | Authorization 헤더 없음 |
| A006 | Forbidden | 접근 권한이 없습니다 | 403 | 권한 부족 |
| **User** |
| U001 | User Not Found | 사용자를 찾을 수 없습니다 | 404 | 존재하지 않는 사용자 |
| U002 | Duplicate Provider | 이미 등록된 소셜 계정입니다 | 409 | 중복 소셜 계정 |
| **Content** |
| CT001 | Content Not Found | 콘텐츠를 찾을 수 없습니다 | 404 | 존재하지 않는 콘텐츠 |
| CT002 | Invalid Status Transition | 현재 상태에서 수행할 수 없는 동작입니다 | 400 | 상태 전이 불가 |
| CT003 | Instagram Not Connected | 인스타그램 계정 연결이 필요합니다 | 400 | 인스타그램 미연결 |
| CT004 | File Size Exceeded | 파일 크기가 제한을 초과했습니다 | 400 | 파일 크기 초과 |
| CT005 | Content Access Denied | 본인의 콘텐츠만 접근할 수 있습니다 | 403 | 타인 콘텐츠 접근 |
| CT006 | Schedule Time Invalid | 예약 시간은 현재 이후여야 합니다 | 400 | 과거 시간 예약 |
| CT007 | Publish Failed | 인스타그램 게시에 실패했습니다 | 502 | 게시 실패 |
| CT008 | Caption Too Long | 캡션은 2,200자를 초과할 수 없습니다 | 400 | 캡션 길이 초과 |
| CT009 | Media Not Found | 미디어를 찾을 수 없습니다 | 404 | 존재하지 않는 미디어 |
| CT010 | Media Not Uploaded | 업로드가 완료되지 않은 미디어가 있습니다 | 400 | 미업로드 미디어 존재 |
| **Common** |
| C001 | Invalid Input | 잘못된 입력입니다 | 400 | 요청 body 검증 실패 |
| C002 | Internal Error | 서버 내부 오류 | 500 | 예상치 못한 서버 오류 |
| C003 | Resource Not Found | 리소스를 찾을 수 없습니다 | 404 | 일반 404 |
| C004 | Duplicate Resource | 이미 존재하는 리소스입니다 | 409 | 일반 중복 |

## 도메인별 가이드

| 도메인 | 문서 | 설명 |
|--------|------|------|
| [Auth](./auth.md) | 인증/인가 | 소셜 로그인, 토큰 갱신, 로그아웃 |
| [User](./user.md) | 사용자 | 사용자 CRUD |
| [Content](./content.md) | 콘텐츠 | Content CRUD, Media 업로드, 게시/예약 |
