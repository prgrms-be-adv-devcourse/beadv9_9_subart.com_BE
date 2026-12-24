# 음악 도메인 완성 계획

content-service 음악 도메인의 domain 계층을 끝낼 때까지 할 일을 적는다.
2026-12-25 기준이다. 단계가 끝날 때마다 고친다.

## 목표

domain 계층을 끝낸다. 처음에는 저장소, application, API, 테이블 생성 방식을 모두 그 뒤로 미뤘다.

2026-12-25에 계획이 바뀌었다. 불변식보다 먼저 어떤 API를 제공할지 정리하기로 하면서, API 기반(OpenAPI 문서, 공통 오류 응답)과 테이블 생성 방식을 먼저 정했다. 같은 날 진행 방식도 정했다. 기능 하나씩 domain부터 API까지 끝낸다("먼저 정할 것" 3).

끝났다고 보는 기준:

1. 음악 테이블 13개의 컬럼이 엔터티와 1대1로 맞는다.
2. 설계 원고 5장의 불변식이 모두 코드에 있고, 불변식마다 위반 입력을 거부하는 단위 테스트가 있다.
3. 애그리거트를 잇는 규칙(domain service 3개)이 있다.
4. `music/domain`이 application, infrastructure, presentation을 참조하지 않는다.

## 지금 상태

| 항목 | 상태 |
| --- | --- |
| `main` | `6d6c779`. 음악 엔터티 12개와 OpenAPI 설정이 들어 있다 |
| PR #8, #13, #16 | 병합했다(2026-12-24~25). 병합 커밋은 `3b84181`, `f8edb17`, `6d6c779`다. 리뷰어 승인 없이 병합했다 |
| 이슈 #3 | 음악 엔터티 상위 이슈. 하위 #4, #12는 닫혔고 #6(불변식), #20(테이블 생성)이 열려 있다 |
| 이슈 #6 | Genre·Artist·Track 불변식. 브랜치 `contents/feature/6-music-invariants`. 시작 전 |
| 이슈 #14 | content-service 기본 API 상위 이슈. 하위 #15(OpenAPI 문서, `/health`)는 닫혔고 #21(공통 오류 응답)이 열려 있다 |
| 이슈 #20 | 테이블 생성 방식(Flyway). 결정과 이유를 본문에 적었다. 구현은 시작 전 |
| 이슈 #21 | 공통 오류 응답. 브랜치 `common/feature/21-error-response`에 커밋 4개(`2c58a73`). 푸시하지 않았고 `./gradlew build`를 아직 돌리지 못했다 |

지나온 일: PR #5를 리뷰어 승인 없이 병합했다가 PR #7로 되돌렸고, 같은 변경을 PR #8로 다시 올렸다. PR #8은 2026-12-24에, PR #13과 #16은 2026-12-25에 리뷰어 승인 없이 병합했다(PO 결정).

브랜치 `contents/feature/6-music-invariants`는 되돌리기 전의 `main`(`87a94c5`)에서 만들었다. 이 브랜치의 `PLAN.md` 커밋은 아직 푸시하지 않았다. `PLAN.md`는 이 브랜치에만 있다.

이 브랜치의 엔터티는 PR #13 이전 모습이다. `@UuidGenerator`를 쓰고, 금액이 `long`이고, 남은 구조가 없다. 불변식을 쓰기 전에 `git merge origin/main`으로 맞춘다. 2026-12-25에 임시 복제본에서 `6d6c779`를 합쳐 봤고 충돌이 없었다.

## 다음에 할 일

위에서부터 한다.

1. **공통 오류 응답(#21)을 올린다.** `common/feature/21-error-response`를 `./gradlew build`로 확인하고 푸시한 뒤 PR을 연다.
2. **남은 결정을 정한다.** 리뷰 없이 병합하는 규칙("먼저 정할 것" 5), 세션 헤더 이름, 이슈 #20의 남은 항목(순서가 뒤바뀐 파일, 기준 데이터, 파티션, FK)이다.
3. **테이블 생성 방식(#20)을 적용한다.** Flyway 의존성, `validate`, 음악 기준 테이블 SQL, 매핑 테스트. 이슈 본문의 "정할 것"(순서가 뒤바뀐 파일, 기준 데이터, 파티션, FK)을 먼저 정한다. enum 컬럼은 정했다.
4. **불변식 브랜치를 `main`에 맞춘다.** `contents/feature/6-music-invariants`에서 `git merge origin/main`을 한다. 팩토리가 `UuidV7`과 `AssignedIdEntity`를 쓴다.
5. **기능 단위로 구현한다.** 기능 하나마다 팩토리·불변식, 저장소, 서비스, 컨트롤러, 테스트를 끝낸다. `GET /music/genres`, 아티스트 등록·조회, 트랙 등록·가격 순이다. 팩토리와 불변식은 직접 쓰고 회의하면서 진행한다. 규칙 위반은 `BusinessException`과 오류 코드로 알린다(#21이 병합된 뒤). 아래 "순서"의 체크리스트는 애그리거트별 불변식 목록으로 계속 쓴다. 값 객체 7개의 검증하는 생성자와 단위 테스트는 각 애그리거트의 불변식과 함께 넣는다.
6. **금액 타입을 다른 서비스와 맞춘다.** 지금 `numeric(19,2)`는 임시값이다. 정산 브랜치(`feature/11-settlement-entities`)의 금액 필드는 `long`이다. 원 단위 정수만 받을지도 함께 정한다.

## 작업 규칙

- **리뷰어**: `main`으로 가는 PR에는 반드시 리뷰어를 지정하고, 승인 뒤에 병합한다(2026-12-23). 리뷰어는 upswp다. PR #8, #13, #16은 승인 없이 병합했다. 규칙을 그대로 둘지는 "먼저 정할 것" 5에서 정한다.
- **단위**: 이슈 하나를 브랜치 하나, PR 하나로 처리한다. 음악 엔터티의 하위 이슈는 #3 아래에, 기본 API의 하위 이슈는 #14 아래에 둔다.
- **역할**: 팩토리, 행위 메서드, 불변식 검증은 직접 작성한다. ERD를 엔터티·enum·값 객체 필드로 옮기는 구조 매핑은 맡겨도 된다.
- **리뷰를 기다리는 동안**: 다음 작업 브랜치를 `main`이 아니라 앞 작업 브랜치에서 만든다. PR은 앞 PR이 병합된 뒤에 올리고, 올리기 전에 `git merge origin/main`으로 맞춘다. 푸시한 브랜치는 rebase하지 않는다.
- **검증**: `./gradlew build --offline`, 단위 테스트, 구조를 바꿨으면 DDL 대조.
- **기록**: 결정과 이유는 이슈나 커밋 메시지에 상세히 남긴다(2026-12-25).

## 먼저 정할 것

1. **ID를 어디서 만드는가.** 정했다(2026-12-24). 객체를 만들 때 넣는다.
   - 팩토리와 내부 엔터티의 생성자에서 `UuidV7.generate()`로 채운다. 넣지 않고 저장하면 `IdentifierGenerationException`이 난다.
   - 저장소로 직접 저장하는 루트 7개는 `AssignedIdEntity`를 상속한다. Spring Data `save()`가 `isNew()`를 보고 `persist`로 간다. 상속하지 않으면 ID가 있는 새 객체를 `merge`해서 SELECT가 먼저 나가고 복사본이 관리된다.
   - 읽어 온 엔터티에 자식을 추가한 뒤에는 `save()`를 다시 부르지 않는다. 다시 부르면 새 자식마다 SELECT가 나가고 복사본이 관리된다.
   - `addPrice`는 새 가격 버전을 목록에 넣고 `currentPriceVersionId`를 같은 메서드에서 바꾼다. 새 트랙과 첫 가격 버전을 한 트랜잭션에서 만들 때는 저장한 뒤에 가리킨다. ERD의 `current_price_version_id` FK가 즉시 검사라서, 가리킨 채로 저장하면 FK 위반이 난다.
   - 복합 키 엔터티(`MusicPlaybackEligibility`, `MusicReleaseTrack`)와 `MusicGenre`는 UUID를 만들지 않는다.
2. **남은 구조를 어느 이슈로 올리는가.** 정했다(2026-12-24). 구조만 한 이슈, 한 PR로 먼저 올리고 불변식은 애그리거트별 이슈 3개로 간다. 리뷰어가 ERD 대조만 보면 되고 "끝났다고 보는 기준" 1번이 먼저 닫힌다.
   - 구조 브랜치는 PR #8의 브랜치 끝에서 만들었다. `main`에는 Genre·Artist·Track 엔터티가 아직 없어서, 이 브랜치(`87a94c5` 기준)에서 만들면 `main`과 합친 결과에 그 엔터티가 빠져 CI가 실패한다.
   - AudioVersion, Release, 재생 자격·허가의 불변식 브랜치는 구조 브랜치에서 만든다.
3. **domain 규칙과 API 중 무엇을 먼저 하는가.** 정했다(2026-12-25). 기능 단위로 간다.
   - 고르지 않은 안: domain 먼저. 아래 "순서" 1~6을 끝낸 뒤 저장소와 API로 간다.
   - 고른 안: 기능 단위. 기능 하나마다 팩토리·불변식, 저장소, 서비스, 컨트롤러, 테스트를 끝낸다. 순서 안은 `GET /music/genres`, 아티스트 등록·조회, 트랙 등록·가격, 발매·업로드·재생이다.
   - 이유: 지금 엔터티에는 공개 생성자, 팩토리, 세터가 없어서 쓰기 API는 그 애그리거트의 팩토리가 있어야 만들 수 있다. 애그리거트 7개의 규칙을 한꺼번에 쓰면 실제 요청과 저장으로 확인하지 못한 채 쌓이고, 다른 서비스는 그동안 API 계약을 기다린다.
4. **API 공통 규칙.** 일부만 정했다.
   - 오류 응답: 정했다(2026-12-25). RFC 9457 Problem Details에 `code`와 `errors`를 붙이고 `common` 모듈이 낸다(#21).
   - 성공 응답: 정했다(2026-12-25). `ApiResponse<T>` 같은 래퍼로 감싸지 않는다. DTO를 그대로 돌려주고, 상태 코드나 헤더를 바꿔야 할 때만 `ResponseEntity<T>`를 쓴다. 이유는 이슈 #21의 참고와 커밋 `2c58a73`에 적었다.
   - domain의 예외: 정했다(2026-12-25). domain이 `common`의 `BusinessException`을 직접 던진다. `com.subart.common.error`는 Spring 없는 순수 Java다. 지금 `IllegalArgumentException`을 던지는 `Money`, `Isrc`, `MusicGenreCode`는 불변식을 쓸 때 함께 바꾼다.
   - 로그인한 사용자: Redis 세션으로 한다(2026-12-25). 게이트웨이가 세션을 확인하고 회원 ID와 역할을 헤더로 넘기는 안이 있다. 헤더 이름은 user-service 담당자와 정한다.
   - 게이트웨이 라우트: `/music/**`, `/admin/music/**`를 `content-music-route`로 따로 두는 안이다. 첫 `/music` 컨트롤러의 PR에 넣는다. `/internal/music/**`은 넣지 않는다.
5. **리뷰 없이 병합하는 규칙.** 정하지 않았다. CONTRIBUTING은 승인 뒤 병합인데 PR #8, #13, #16을 승인 없이 병합했다. PR #13의 리뷰 항목 5개와 PR #16의 4개가 확인되지 않은 채 남았다.

## 순서

의존 방향대로 간다. Track은 음원 버전을 가리키고, 발매 검사는 음원 버전을 읽고, 재생 허가는 트랙과 음원 버전을 읽는다.

### 0. PR #8, #13, #16 병합

- [x] merge commit으로 병합했다(`3b84181`, `f8edb17`, `6d6c779`). 리뷰어 승인은 받지 않았다
- [x] 이슈 #4, #12, #15가 닫혔다
- [x] 로컬 `main`을 `6d6c779`로 맞추고 병합된 로컬 브랜치 3개를 지웠다
- [ ] 원격의 병합된 브랜치 3개 삭제

### 1. Genre·Artist·Track 불변식 (#6)

체크리스트는 이슈 #6 본문에 있다. 직접 작성한다.

- [x] ID를 어디서 만들지 정한다(만들 때 넣는다)
- [ ] 장르: `register`, `rename`, `reorder`, `deactivate`, `activate`
- [ ] Artist: `create`, `rename`, `updateProfile`, `changeGenres`
- [ ] Track: 생성 규칙, `updateInfo`, `replaceCredits`, `addPrice`, `hide`, `unhide`, `takeDown`, `restore`, 상태 불변식
- [ ] 컬렉션을 읽기 전용으로 내준다
- [ ] `git merge origin/main`으로 맞춘 뒤 작업하고 PR을 올린다(리뷰어 upswp)

만들 때 살필 점:

- `replaceCredits`: Hibernate는 flush할 때 INSERT를 DELETE보다 먼저 내보낸다. 크레딧을 지우고 같은 `(role, displayName)`으로 다시 넣으면 유니크 제약에 걸린다. 남길 것은 남기고 바뀐 것만 넣고 빼는 방식이 안전하다.
- `@Getter`가 `credits`, `priceVersions`, `genres`를 수정 가능한 채로 내준다.
- 팩토리와 내부 엔터티의 생성자는 `id`부터 채운다.

### 2. AudioVersion

설계 원고 5.4, 상태 전이는 `음악_기능_및_흐름_정의` 6.1.

- [ ] 하위 이슈와 브랜치를 만든다
- [x] 구조: `music_audio_version`(30), `music_audio_rendition`(12), `music_rights_declaration`(13)
- [x] enum 5개: `MusicAudioVersionStatus`, `MusicAudioRejectionReason`, `MusicRenditionKind`, `MusicTrustSociety`, `MusicDuplicateReviewStatus`
- [x] 값 객체 5개의 필드: `PreviewWindow`, `AudioSpec`, `LoudnessProfile`, `StoredObject`, `Fingerprint`
- [ ] 값 객체 5개의 검증하는 생성자와 단위 테스트
- [ ] 처리 상태 전이: `requestUpload`, `markUploaded`, `startValidation`, `reject`, `startTranscoding`, `complete`, `fail`
- [ ] READY 뒤에는 원본·측정값·재생본을 바꾸지 않는다. 재생본은 TRANSCODING에서만 추가한다
- [ ] 미리듣기 구간: 트랙 안, 15~60초, 길이의 절반 이하
- [ ] 권리 확인과 중복 검토: `declareRights`, `flagDuplicate`, `flagSelfDuplicate`, `resolveDuplicate`, `isReleasable`

만들 때 살필 점:

- `AudioSpec`은 컬럼이 nullable이라 필드를 `Integer`, `Short`로 두었다. 값 객체의 컬럼이 모두 NULL이면 Hibernate는 값 객체 자체를 null로 읽는다(`source`, `spec`, `loudness`, `fingerprint`).
- `Fingerprint`는 `@Getter`가 `int[]`를 그대로 내준다.
- 재생본은 `cascade ALL`이고 `orphanRemoval`은 없다. `MusicAudioRendition`에는 `@Immutable`을 붙이지 않았다. 권리 확인만 `@Immutable`이다.

### 3. Release

설계 원고 5.2, 상태 전이는 6.2.

- [ ] 하위 이슈와 브랜치를 만든다
- [x] 구조: `music_release`(16), `music_release_track`(4). `music_release_track`은 복합 PK `(release, disc, track_no)`다
- [x] enum `MusicReleaseType`, 값 객체 `TrackNumber`의 필드. 커버는 `StoredObject`를 다시 쓴다
- [ ] `TrackNumber`의 검증하는 생성자와 단위 테스트
- [ ] 트랙리스트: 번호는 디스크별 1부터 연속, 같은 트랙 중복 금지, 유형별 곡 수(MP-07), DRAFT·SCHEDULED에서만 편집
- [ ] 행위: `editTracklist`, `changeCover`, `schedule`, `cancelSchedule`, `publish`, `takeDown`, `restore`. SCHEDULED면 발매 일시가 있어야 한다

만들 때 살필 점:

- 수록곡의 키는 `MusicReleaseTrackId`(`releaseId` + `TrackNumber`)이고 `@MapsId`로 릴리스에 묶었다.
- 번호가 PK라서 순서를 바꾸면 행을 지우고 새로 넣게 된다. Hibernate가 INSERT를 먼저 내보내므로 같은 트랙을 다른 번호로 옮기면 유니크 `(release_id, track_id)`에 걸린다. `replaceCredits`와 같은 문제다.

### 4. 재생 자격과 재생 허가

설계 원고 5.5, 5.6, 상태 전이는 6.3.

- [ ] 하위 이슈와 브랜치를 만든다
- [x] 구조: `music_playback_eligibility`(12), `music_playback_grant`(8). 재생 자격은 복합 PK `(user, track)`이다
- [x] enum 3개: `MusicEligibilityStatus`, `MusicEligibilitySource`, `MusicPlaybackScope`. 값 객체 `PlaybackResource`의 필드
- [ ] 재생 자격: `grant`, `issueFullPlayback`. 이벤트 순번이 마지막 반영값보다 작으면 무시, ACTIVE에서만 전곡 허가, 제공 개시는 한 번만 기록
- [ ] 재생 허가: 만료는 발급보다 뒤이고 발급 + 3시간 이하

만들 때 살필 점:

- 재생 자격의 키는 `MusicPlaybackEligibilityId`(`userId`, `trackId`)다. 키가 처음부터 채워져 있지만 `AssignedIdEntity`를 상속해서 `save()`가 `persist`로 간다.
- `PlaybackResource`는 설계 원고대로 `resource_path`와 `expires_at`을 묶었고 `issued_at`은 엔터티에 있다. "만료는 발급보다 뒤이고 발급 + 3시간 이하"는 값 객체 혼자서는 검사할 수 없으므로 재생 허가를 만드는 쪽에 둔다.

환불에 걸린 `suspendForRefund`, `revoke`, `restore`는 넣지 않는다. 환불 규칙이 보류 상태다(BR-M10).

### 5. 애그리거트를 잇는 규칙

앞 단계의 엔터티가 모두 있어야 한다.

- [ ] `Track.switchAudioVersion(version)`: 같은 트랙의 READY 버전만 받는다
- [ ] `Track.publishWith(release)`와 DRAFT·SCHEDULED에서 나가는 상태 전이
- [ ] `ReleasePublishingPolicy`: 발매 조건(BR-M02)
- [ ] `OwnerCheckPolicy`: 창작자 확인 재생(BR-M19)
- [ ] `AdminReviewPolicy`: 관리자 검토 재생(BR-M21)

### 6. 도메인 이벤트 타입

- [ ] 이벤트 타입만 정의한다: Track 5개, Release 1개, AudioVersion 2개, 재생 자격 2개

발행은 outbox가 있어야 하므로 domain 밖의 일이다.

## 규모

| 단계 | 테이블 | 컬럼 | enum | 값 객체 | 구조 |
| --- | --- | --- | --- | --- | --- |
| Genre·Artist·Track | 6 | 45 | 4 | 3 | `main`에 있다(PR #8) |
| AudioVersion | 3 | 55 | 5 | 5 | `main`에 있다(PR #13) |
| Release | 2 | 20 | 1 | 1 | `main`에 있다(PR #13) |
| 재생 자격·허가 | 2 | 20 | 3 | 1 | `main`에 있다(PR #13) |

2026-12-24에 엔터티 12개에서 PostgreSQL DDL을 뽑아 `erd/services/content-service.dbml`과 대조했다. 13개 테이블 140개 컬럼의 이름과 NULL 여부, PK와 유니크의 컬럼 구성이 `music_artist_genre`만 빼고 일치한다. 타입과 PK 컬럼 순서의 차이는 "테이블 생성 방식"에 적었다. `price_amount`는 같은 날 엔터티와 ERD를 모두 `numeric(19,2)`로 바꿨다.

## 구조를 옮길 때의 기준

- 값 객체는 `@Embeddable`에 검증하는 생성자를 둔다: `Isrc.java`, `MusicGenreCode.java`, `Money.java`
- 식별자는 UUID v7이고 만들 때 `UuidV7.generate()`로 넣는다. 저장소로 직접 저장하는 루트는 `AssignedIdEntity`를 상속한다. 다른 애그리거트와 다른 서비스는 ID로만 참조한다: `MusicArtist.java`, `MusicTrack.java`
- 금액은 `BigDecimal`이고 컬럼은 `numeric(19,2)`다. `Money`가 소수 자릿수를 2로 맞춘다: `Money.java`
- enum은 `@Enumerated(EnumType.STRING)`으로 두고 DB에서는 `varchar(255)`와 CHECK다. PostgreSQL enum 타입은 쓰지 않는다. 값의 기준은 Java enum이다(2026-12-25): `MusicPublicationStatus.java`
- 내부 엔터티는 `@ManyToOne(fetch = LAZY)`와 `mappedBy`로 잇는다. 지우는 것까지 전파할지는 ERD의 `[delete: cascade]`를 따른다
- nullable은 `erd/services/content-service.dbml`로 확인한다. `erd/09-music.dbml`에 잘못 붙어 있던 `not null` 12곳은 2026-12-24에 되돌렸다. 이 파일에서 다른 서비스의 테이블은 관계 컬럼만 둔 stub이므로 nullable은 소유 서비스의 DBML에서 본다
- DDL은 DB 없이 뽑을 수 있다. Hibernate `SchemaManagementToolCoordinator`에 PostgreSQL dialect와 `hibernate.boot.allow_jdbc_metadata_access=false`를 준다
- 복합 키는 `@EmbeddedId`로 두고 키 클래스는 `Serializable`과 `@EqualsAndHashCode`를 갖는다: `MusicReleaseTrackId.java`, `MusicPlaybackEligibilityId.java`. Jakarta Persistence 3.2부터 `Serializable`은 필수가 아니고 `equals`·`hashCode`는 필수다
- 같은 값 객체를 컬럼 이름만 바꿔 다시 쓸 때는 `@AttributeOverride`를 쓴다: `MusicRelease.cover`, `MusicAudioVersion.source`
- 고치지 않는 기록에는 `@Immutable`을 붙인다: `MusicTrackPriceVersion.java`, `MusicRightsDeclaration.java`, `MusicPlaybackGrant.java`

## domain 밖의 일

처음에는 domain을 끝낸 뒤에 하려던 일이다. 2026-12-25부터 일부를 먼저 진행한다.

- **테이블 생성 방식**: 정했다(2026-12-25, #20). Flyway로 SQL 파일을 적용하고 JPA는 `ddl-auto: validate`로 둔다. 파일 이름은 `V<YYYYMMDD>_<순번>__<도메인>_<설명>.sql`이고, `validate`는 `config-repo/content-service.yml`에만 켠다. 구현은 시작 전이다. 인덱스, CHECK, `music_artist_genre` PK, 재생 허가의 월 단위 파티션은 기준 SQL을 쓸 때 정한다. enum 컬럼은 `varchar(255)`와 CHECK로 둔다(2026-12-25). 값의 기준은 Java enum이고 엔터티(`@Enumerated(EnumType.STRING)` 14곳)는 그대로다. ERD의 음악 enum 컬럼 14개를 이 모양으로 바꿨고 DDL 초안에서 음악 enum의 `CREATE TYPE`이 빠졌다. 기준 SQL의 CHECK 목록이 Java enum과 같은지는 매핑 테스트에서 비교한다. DDL 초안의 FK는 `DEFERRABLE INITIALLY IMMEDIATE`다. 2026-12-24 DDL 대조에서 나온 차이도 여기서 정한다. 길이 없는 `varchar` 9개(객체 키와 경로)가 `varchar(255)`로 나오고, 복합 PK의 컬럼 순서가 ERD와 다르다(`music_release_track`은 `disc_no, track_no, release_id`, `music_playback_eligibility`는 `track_id, user_id`). 금액 자릿수 `numeric(19,2)`는 임시값이라 다른 서비스와 맞춘다. `current_price_version_id` FK를 즉시 검사로 둘지 `DEFERRABLE`로 둘지도 여기서 정한다.
- **DB 매핑 테스트**: 2026-12-24에 PostgreSQL 16에서 손으로 돌려, 루트 7개의 `save()`가 SELECT 없이 INSERT만 내보내는 것과 cascade INSERT, 낙관적 잠금 증가를 확인했다. 테스트 코드는 아직 없다. `orphanRemoval`과 유니크 제약은 확인하지 않았다. 저장소를 만들 때 함께 넣는다. 테스트용 DB는 Testcontainers의 PostgreSQL로 정했다(2026-12-25, #20).
- **저장소, application, API**: 활성 장르 코드 확인(BR-M22), 활동명 중복, 소유자 일치처럼 조회가 필요한 검증이 여기에 온다. API 초안은 `음악_기능_및_흐름_정의` 3장에 있다. OpenAPI 문서(springdoc 3.3.0, `/swagger-ui.html`)는 PR #16으로 들어갔다. 공통 오류 응답은 #21에서 진행한다.
- **이벤트 발행**: outbox, inbox.
- **domain과 JPA 애노테이션**: `package-info.java`의 "ORM 저장 세부에 종속되지 않는다"를 어디까지로 볼지. PR #8 리뷰에 물어 두었다. 2026-12-24부터 `AssignedIdEntity`가 Spring Data의 `Persistable`을 import한다.
- **README 모듈 표**: v1.17 전체(서비스 8개, 테이블 74개) 반영.
- **브랜치 이름 규칙**: CONTRIBUTING(`<type>/<이슈번호>-<설명>`), 설계 원고의 2차 회의 규칙(`subart/content/music/feature/...`), 실제 브랜치(`contents/feature/...`)가 서로 다르다.

## 참고

- ERD: `../docs/versions/v1.17/erd/services/content-service.dbml`
- 애그리거트, 값 객체, enum: `../docs/versions/v1.17/source/설계자료/음악_ERD_애그리거트_정의.md` 5, 6, 7장
- 업무 규칙과 상태 전이: `../docs/versions/v1.17/source/설계자료/음악_기능_및_흐름_정의.md` 2장, 6장
- Money 규칙: `../docs/versions/v1.16/source/설계자료/Enum_VO_명세.md` V-08, V-09
- API 초안: `../docs/versions/v1.17/source/설계자료/음악_기능_및_흐름_정의.md` 3장
- 공통 오류 응답: `common/src/main/java/com/subart/common`(브랜치 `common/feature/21-error-response`), 이슈 #21
- 테이블 생성 방식: 이슈 #20, DDL 초안 `../docs/versions/v1.17/config-docs/ERD/02_content-service/content-service.postgres.sql`
