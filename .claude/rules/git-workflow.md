# Git 워크플로우

## 커밋 메시지

형식: `<type>(<scope>): <subject>`

- 한글 사용
- subject: 50자 이내
- 마침표 없음

### type

| type | 용도 |
|------|------|
| `feat` | 새 기능 |
| `fix` | 버그 수정 |
| `refactor` | 리팩터링 (기능 변경 없음) |
| `test` | 테스트 추가/수정 |
| `docs` | 문서 변경 |
| `chore` | 빌드, 설정, 도구 변경 |
| `style` | 코드 포맷팅 (기능 변경 없음) |

### scope

모듈명 또는 도메인명: `api`, `batch`, `common`, `user`, `video`, `gradle`

### 예시

```
feat(user): 회원가입 API 추가
fix(video): 비디오 목록 페이지네이션 오류 수정
refactor(common): BaseEntity 생성일시 필드 변경
test(user): 로그인 서비스 단위 테스트 추가
chore(gradle): Spring Boot 4.0.4로 업그레이드
```

## 커밋 전 필수 사항

1. **3문단 요약**: 변경 내용을 사용자에게 3문단으로 요약 설명
2. **빌드 확인**: `./gradlew build` 통과
3. **변경 파일 확인**: 의도하지 않은 파일 포함 여부 검토

## PR 규칙

- 제목: 커밋 메시지와 동일한 형식
- 본문:
  - 변경 사항 요약
  - 변경 이유
  - 테스트 결과
- 하나의 PR은 하나의 논리적 변경 단위
