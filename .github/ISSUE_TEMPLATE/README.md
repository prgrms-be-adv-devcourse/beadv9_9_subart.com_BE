# 이슈 템플릿 사용법

이슈는 "무엇을 왜 할지"를 작업 전에 적어 두는 글이다. 이 저장소는 이슈 하나를 브랜치 하나, PR 하나로 이어서 작업한다.

이슈 템플릿은 커밋 type과 1:1로 맞춘 입력 폼이다. 이슈 제목의 `[type]`, 브랜치 이름의 `<type>`, 커밋 메시지의 `[type]`에 같은 값을 쓴다.

| 템플릿 | 파일 | 쓸 때 | 자동 라벨 |
| --- | --- | --- | --- |
| 기능 (feature) | `01-feature.yml` | 새 기능·동작·API를 제안하고 계획할 때 | `enhancement` |
| 버그 (fix) | `02-fix.yml` | 잘못된 동작을 알릴 때 | `bug` |
| 긴급 수정 (hot-fix) | `03-hot-fix.yml` | 운영 장애나 긴급 결함을 알릴 때 | `bug` |
| 리팩터링 (refactor) | `04-refactor.yml` | 외부 동작을 유지하면서 내부 구조를 개선할 때 | 없음 |
| 테스트 (test) | `05-test.yml` | 테스트·픽스처만 추가하거나 고칠 때 | 없음 |
| 문서 (docs) | `06-docs.yml` | 문서나 설명 주석을 바꿀 때 | `documentation` |
| 포매팅 (style) | `07-style.yml` | 동작이 같은 포매팅·공백을 정리할 때 | 없음 |
| 성능 개선 (perf) | `08-perf.yml` | 측정 근거가 있는 성능 문제를 개선할 때 | 없음 |
| 빌드·의존성 (build) | `09-build.yml` | 빌드 설정·도구·의존성을 바꿀 때 | 없음 |
| CI (ci) | `10-ci.yml` | CI 작업 흐름이나 자동 검사를 바꿀 때 | 없음 |
| 유지보수 (chore) | `11-chore.yml` | 위 유형에 해당하지 않는 저장소 유지보수 | 없음 |

## 이슈 만들기

1. 저장소 위쪽의 **Issues** 탭에서 **New issue**를 누른다. 터미널에서는 `gh issue create --web`으로 같은 화면을 연다.
2. 템플릿 목록에서 작업 성격에 맞는 것을 고른다. 맞는 것이 없으면 "유지보수 (chore)"를 쓴다. 빈 이슈는 `config.yml`에서 꺼 두었다.
3. 제목에 미리 들어 있는 `[type] ` 뒤에 한 줄 요약을 쓴다. 예: `[feature] OAuth 로그인 콜백 추가`
4. 폼을 채운다. 필수 항목을 비우면 제출되지 않는다. "대상 모듈"은 여러 개를 고를 수 있다.
5. 버그·긴급 수정은 로그를 붙이기 전에 비밀값(키·토큰·비밀번호)을 지우고 확인란에 체크한다.
6. 오른쪽 **Assignees**에서 담당자를 정한다. 본인이 맡을 이슈라면 자신을 지정한다.
7. 제출하면 제목 옆에 `#12` 같은 번호가 붙는다. 이 번호를 브랜치 이름과 PR에서 쓴다.

템플릿은 `main`에 병합된 뒤부터 선택 화면에 나온다.

## 이슈에서 PR까지

`#12` 이슈 "[feature] OAuth 로그인 콜백 추가"를 맡았다고 하고 순서대로 따라간다.

### 1. 브랜치 만들기

최신 `main`에서 `<type>/<이슈번호>-<짧은-설명>` 이름으로 브랜치를 만든다. type은 이슈 제목의 것과 같고, 설명은 예시처럼 영어 소문자와 하이픈으로 짧게 쓴다.

```bash
git switch main
git pull
git switch -c feature/12-oauth-login
```

### 2. 작업하고 커밋하기

커밋 메시지는 `[type] <변경 요약>` 형식이다. 이슈 하나를 여러 커밋으로 나눠도 된다.

```bash
git add user-service/src/main/java/com/subart/user
git commit -m "[feature] user-service: OAuth 로그인 콜백 추가"
```

### 3. 푸시하고 PR 열기

빌드가 통과하는지 확인하고 브랜치를 올린다.

```bash
./gradlew build
git push -u origin feature/12-oauth-login
```

푸시한 뒤 저장소 페이지에 뜨는 **Compare & pull request**를 누르거나 `gh pr create --web`을 실행한다. PR 본문에는 PR 템플릿이 자동으로 들어간다. 병합 대상(base)이 `main`인지 확인한다.

### 4. PR에 이슈 연결하기

PR 본문의 "관련 이슈"에 이슈 번호를 적는다.

```
- close #12
```

- `close #12`라고 적으면 PR이 `main`에 병합될 때 `#12` 이슈가 자동으로 닫힌다. 이슈를 따로 닫지 않아도 된다.
- 연결되면 이슈 화면 오른쪽 **Development**에 이 PR이 표시된다.
- 이슈를 여러 개 닫으려면 번호마다 `close`를 붙인다. 예: `close #12, close #15`
- 일부만 끝나서 이슈를 열어 두려면 `close` 없이 `#12`만 적는다. 링크만 걸리고 닫히지 않는다.

### 5. 병합한 뒤

리뷰어 승인과 CI 통과 뒤 병합하면 이슈가 닫힌다. PR 화면의 **Delete branch**로 원격 브랜치를 지우고, 로컬도 정리한다.

```bash
git switch main
git pull
git branch -d feature/12-oauth-login   # 스쿼시 병합이었다면 -D
```

## 템플릿을 추가하거나 고칠 때

- 폼 파일(`.yml`)의 맨 위에 `name`, `description`, `title`, `labels`를, `body`에 입력 항목을 적는다. 문법은 GitHub 문서의 "Syntax for issue forms"를 따른다.
- 파일 이름 앞의 숫자가 선택 화면의 순서다.
- 커밋 type을 추가하면 [CONTRIBUTING.md](../../CONTRIBUTING.md)의 type 표, 위 표, 폼 파일을 함께 고친다.
- 모듈을 추가하면 각 폼의 "대상 모듈" 선택지에도 추가한다.
- `labels`에는 저장소에 이미 있는 라벨만 적는다. 없는 라벨은 적용되지 않는다.
- 이 README는 템플릿 형식이 아니어서 선택 화면에 나오지 않는다.
