# 협업 규칙

## 작업 흐름

1. 작업의 type에 맞는 템플릿으로 이슈를 만든다 ([사용법](.github/ISSUE_TEMPLATE/README.md)).
2. `main`에서 작업 브랜치를 만든다.
3. 작업 후 `./gradlew build`가 통과하는지 확인하고 PR을 올린다.
4. 리뷰어 1명 이상의 승인과 CI 통과 뒤 병합한다. `main`에는 직접 푸시하지 않는다.

## 브랜치 이름

`<type>/<이슈번호>-<짧은-설명>` — 예: `feature/12-oauth-login`, `fix/27-cart-duplicate-item`

## 커밋 메시지

첫 줄은 `[type] <변경 요약>` 형식으로 쓴다. 영역을 밝힐 때는 `[type] <영역>: <변경 요약>`.
한 커밋에는 한 가지 목적만 담는다.

```
[feature] user-service: OAuth 로그인 콜백 추가
[fix] 장바구니에 같은 회차가 중복으로 담기는 문제 수정
```

| type | 사용할 때 |
| --- | --- |
| `feature` | 새 기능·동작·API 추가 |
| `fix` | 잘못된 동작 수정 |
| `hot-fix` | 운영 장애·긴급 결함 수정 |
| `refactor` | 외부 동작을 유지한 내부 구조 개선 |
| `test` | 테스트·픽스처만 변경 |
| `docs` | 문서·주석만 변경 |
| `style` | 동작이 같은 포매팅 정리 |
| `perf` | 측정 근거가 있는 성능 개선 |
| `build` | 빌드 설정·의존성 변경 |
| `ci` | CI 작업 흐름 변경 |
| `chore` | 그 밖의 저장소 유지보수 |

## 코드 규칙

- 각 서비스는 `presentation → application → domain` 방향으로만 의존한다. `infrastructure`는 application·domain이 정의한 인터페이스를 구현한다.
- 다른 서비스의 테이블을 직접 읽거나 쓰지 않는다. 소유 서비스의 API를 호출한다.
- 들여쓰기·줄바꿈은 `.editorconfig`를 따른다 (Java·Gradle 4칸, YAML 2칸).
- 비밀값(키·토큰·비밀번호)은 커밋하지 않는다. 설정에는 `${ENV_NAME:기본값}` 형태로만 적는다.
- 포트·DB·라우트 같은 설정은 `config-server/src/main/resources/config-repo/`에서 바꾼다.
