# User API 가이드

## 설계 의도

사용자 CRUD API입니다. 모든 엔드포인트에 JWT 인증이 필요합니다.

> 사용자 생성은 로그인 시 자동으로 이루어집니다 (첫 로그인 = 회원가입).
> `POST /users`는 관리 목적으로 존재하며, 일반적인 FE 플로우에서는 사용하지 않습니다.

삭제는 soft delete 방식입니다. 삭제된 사용자는 API 응답에 나타나지 않습니다.

---

## 엔드포인트

### GET /api/v1/users/{id}

사용자 단건 조회. **인증 필요**.

**Response** `200 OK`
```json
{
  "success": true,
  "data": {
    "id": 1,
    "provider": "GOOGLE",
    "providerId": "google-uid-123",
    "email": "user@example.com",
    "nickname": "홍길동",
    "profileImageUrl": "https://cdn.example.com/pic.jpg",
    "role": "USER",
    "createdAt": "2026-03-01T12:00:00",
    "updatedAt": "2026-03-01T12:00:00"
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123"
  }
}
```

| 필드 | 타입 | nullable | 설명 |
|------|------|----------|------|
| data.id | number | | 사용자 ID |
| data.provider | string | | `GOOGLE` / `APPLE` / `INSTAGRAM` / `MASTER` |
| data.providerId | string | | 소셜 제공자에서의 고유 ID |
| data.email | string | | 이메일 |
| data.nickname | string | | 닉네임 (최대 100자) |
| data.profileImageUrl | string | O | 프로필 이미지 URL (최대 512자) |
| data.role | string | | `USER` / `MASTER` |
| data.createdAt | string | | 생성일시 (ISO 8601) |
| data.updatedAt | string | | 수정일시 (ISO 8601) |

**에러**

| code | 상황 |
|------|------|
| U001 | 존재하지 않는 사용자 ID |

---

### GET /api/v1/users

사용자 목록 조회 (페이지네이션). **인증 필요**.

**Query Parameters**

| 파라미터 | 타입 | 기본값 | 설명 |
|----------|------|--------|------|
| page | number | 0 | 페이지 번호 (0부터 시작) |
| size | number | 20 | 페이지 크기 |
| sort | string | | 정렬 기준 (예: `createdAt,desc`) |

**Response** `200 OK`
```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "provider": "GOOGLE",
      "providerId": "google-uid-123",
      "email": "user@example.com",
      "nickname": "홍길동",
      "profileImageUrl": null,
      "role": "USER",
      "createdAt": "2026-03-01T12:00:00",
      "updatedAt": "2026-03-01T12:00:00"
    }
  ],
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

- `data`: 사용자 목록 배열
- `metadata.pagination`: 페이지네이션 정보

---

### POST /api/v1/users

사용자 생성. **인증 필요**.

> 일반 FE 플로우에서는 사용하지 않습니다. 로그인 시 자동 생성됩니다.

**Request**
```json
{
  "provider": "GOOGLE",
  "providerId": "google-uid-123",
  "email": "user@example.com",
  "nickname": "홍길동",
  "profileImageUrl": "https://cdn.example.com/pic.jpg"
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| provider | string | O | `GOOGLE` / `APPLE` / `INSTAGRAM` / `MASTER` |
| providerId | string | O | 소셜 제공자에서의 고유 ID |
| email | string | O | 이메일 (형식 검증) |
| nickname | string | O | 닉네임 (최대 100자) |
| profileImageUrl | string | | 프로필 이미지 URL (최대 512자) |

**Response** `201 Created`
```json
{
  "success": true,
  "data": {
    "id": 1,
    "provider": "GOOGLE",
    "providerId": "google-uid-123",
    "email": "user@example.com",
    "nickname": "홍길동",
    "profileImageUrl": "https://cdn.example.com/pic.jpg",
    "role": "USER",
    "createdAt": "2026-03-01T12:00:00",
    "updatedAt": "2026-03-01T12:00:00"
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123"
  }
}
```

**에러**

| code | 상황 |
|------|------|
| U002 | 이미 등록된 provider + providerId 조합 |
| C001 | 필수 필드 누락, 이메일 형식 오류 등 |

---

### PATCH /api/v1/users/{id}

사용자 정보 수정. **인증 필요**.
전달한 필드만 변경됩니다 (partial update).
모든 필드가 optional이므로 빈 body(`{}`) 전송 시 변경 없이 200 응답합니다.

**Request**
```json
{
  "nickname": "새 닉네임",
  "profileImageUrl": "https://cdn.example.com/new-pic.jpg"
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| nickname | string | | 변경할 닉네임 (최대 100자) |
| profileImageUrl | string | | 변경할 프로필 이미지 URL (최대 512자) |

**Response** `200 OK`
```json
{
  "success": true,
  "data": {
    "id": 1,
    "provider": "GOOGLE",
    "providerId": "google-uid-123",
    "email": "user@example.com",
    "nickname": "새 닉네임",
    "profileImageUrl": "https://cdn.example.com/new-pic.jpg",
    "role": "USER",
    "createdAt": "2026-03-01T12:00:00",
    "updatedAt": "2026-03-01T12:30:00"
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:30:00",
    "requestId": "abc-456"
  }
}
```

**에러**

| code | 상황 |
|------|------|
| U001 | 존재하지 않는 사용자 ID |

---

### DELETE /api/v1/users/{id}

사용자 삭제 (soft delete). **인증 필요**.

**Response** `204 No Content`

Body 없음.

**에러**

| code | 상황 |
|------|------|
| U001 | 존재하지 않는 사용자 ID |
