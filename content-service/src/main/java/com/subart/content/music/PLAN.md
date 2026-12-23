# 음악 도메인 완성 계획

content-service 음악 도메인의 domain 계층을 끝낼 때까지 할 일을 적는다.
2026-12-24 기준이다. 단계가 끝날 때마다 고친다.

## 목표

domain 계층을 먼저 끝낸다. 저장소, application, API, 테이블 생성 방식은 그 뒤로 미룬다.

끝났다고 보는 기준:

1. 음악 테이블 13개의 컬럼이 엔터티와 1대1로 맞는다.
2. 설계 원고 5장의 불변식이 모두 코드에 있고, 불변식마다 위반 입력을 거부하는 단위 테스트가 있다.
3. 애그리거트를 잇는 규칙(domain service 3개)이 있다.
4. `music/domain`이 application, infrastructure, presentation을 참조하지 않는다.

## 지금 상태

| 항목 | 상태 |
| --- | --- |
| `main` | `dd2fee8`. 음악 엔터티가 없는 상태다 |
| PR #8 | 엔터티 구조(Genre·Artist·Track, 테이블 6개). 리뷰어 upswp, CI 통과, 승인 대기. `close #4` |
| 이슈 #3 | 상위 이슈. 하위는 #4(구조), #6(불변식) |
| 이슈 #6 | Genre·Artist·Track 불변식. 브랜치 `contents/feature/6-music-invariants` |
| 남은 구조 | 테이블 7개를 2026-12-24에 옮겨 로컬 브랜치 `contents/feature/music-remaining-structure`에 커밋 3개로 넣었다. PR #8의 브랜치 끝(`8bc68ef`)에서 만들었다. 이슈, 푸시, PR은 아직이다. 이슈 번호를 받으면 브랜치 이름에 번호를 넣는다 |

지나온 일: PR #5를 리뷰어 승인 없이 병합했다가 PR #7로 되돌렸고, 같은 변경을 PR #8로 다시 올렸다.

브랜치 `contents/feature/6-music-invariants`는 되돌리기 전의 `main`(`87a94c5`)에서 만들어서 엔터티 코드가 들어 있다. PR #8을 기다리지 않고 작업할 수 있다. 이 브랜치의 `PLAN.md` 커밋은 아직 푸시하지 않았다. `PLAN.md`는 이 브랜치에만 있다.

## 다음에 할 일

위에서부터 한다.

1. **구조 PR을 올린다.** `./gradlew build --offline`으로 확인한 뒤 이슈를 만들고, 브랜치 이름에 이슈 번호를 넣고, 푸시하고, `main`으로 PR을 올린다(리뷰어 upswp). 구조 파일 25개는 Gradle로 빌드한 적이 없다. 실제 Hibernate·JPA jar로 컴파일하고 DDL을 뽑아 ERD와 대조한 것까지만 했고, 그때 Lombok은 스텁이었다.
2. **PR #8, 구조 PR 순서로 리뷰를 받고 병합한다.** 구조 PR에는 PR #8이 병합되기 전까지 PR #8의 커밋 5개가 함께 보인다.
3. **ID를 어디서 만들지 정한다.** "먼저 정할 것" 1번. 불변식을 쓰기 전에 정한다.
4. **불변식을 쓴다.** 순서 1(#6)부터 6까지. 회의하면서 진행한다. 값 객체 7개의 검증하는 생성자와 단위 테스트는 각 애그리거트의 불변식과 함께 넣는다.

## 작업 규칙

- **리뷰어**: `main`으로 가는 PR에는 반드시 리뷰어를 지정하고, 승인 뒤에 병합한다(2026-12-23). 리뷰어는 upswp다.
- **단위**: 이슈 하나를 브랜치 하나, PR 하나로 처리한다. 하위 이슈는 #3 아래에 둔다.
- **역할**: 팩토리, 행위 메서드, 불변식 검증은 직접 작성한다. ERD를 엔터티·enum·값 객체 필드로 옮기는 구조 매핑은 맡겨도 된다.
- **리뷰를 기다리는 동안**: 다음 작업 브랜치를 `main`이 아니라 앞 작업 브랜치에서 만든다. PR은 앞 PR이 병합된 뒤에 올리고, 올리기 전에 `git merge origin/main`으로 맞춘다. 푸시한 브랜치는 rebase하지 않는다.
- **검증**: `./gradlew build --offline`, 단위 테스트, 구조를 바꿨으면 DDL 대조.

## 먼저 정할 것

1. **ID를 어디서 만드는가.** 모든 팩토리의 모양을 정하므로 #6을 시작할 때 정한다.
   - 지금은 `@UuidGenerator`가 `persist` 시점에 만든다. 팩토리에서 만든 객체는 저장 전까지 ID가 없다. `addPrice`에서 새 가격 버전의 ID를 `currentPriceVersionId`에 바로 넣을 수 없다.
   - 팩토리에서 만들면 이 문제가 없고 단위 테스트에서도 ID를 쓸 수 있다. 대신 Spring Data `save()`가 ID가 있는 객체를 기존 행으로 보고 `merge`를 타므로, 새 객체임을 알려 줄 방법이 필요하다. JDK 21에는 UUID v7 생성기가 없다.
   - 복합 키 엔터티(`MusicPlaybackEligibility`, `MusicReleaseTrack`)는 어느 쪽을 골라도 ID가 처음부터 채워져 있다. 새 객체임을 알려 줄 방법은 어차피 필요하다.
2. **남은 구조를 어느 이슈로 올리는가.** 정했다(2026-12-24). 구조만 한 이슈, 한 PR로 먼저 올리고 불변식은 애그리거트별 이슈 3개로 간다. 리뷰어가 ERD 대조만 보면 되고 "끝났다고 보는 기준" 1번이 먼저 닫힌다.
   - 구조 브랜치는 PR #8의 브랜치 끝에서 만들었다. `main`에는 Genre·Artist·Track 엔터티가 아직 없어서, 이 브랜치(`87a94c5` 기준)에서 만들면 `main`과 합친 결과에 그 엔터티가 빠져 CI가 실패한다.
   - AudioVersion, Release, 재생 자격·허가의 불변식 브랜치는 구조 브랜치에서 만든다.

## 순서

의존 방향대로 간다. Track은 음원 버전을 가리키고, 발매 검사는 음원 버전을 읽고, 재생 허가는 트랙과 음원 버전을 읽는다.

### 0. PR #8 병합

- [ ] upswp 승인
- [ ] merge commit으로 병합하고 이슈 #4가 닫혔는지 확인
- [ ] 로컬 `main` 갱신, 브랜치 `contents/feature/4-figure-entity` 삭제

### 1. Genre·Artist·Track 불변식 (#6)

체크리스트는 이슈 #6 본문에 있다. 직접 작성한다.

- [ ] ID를 어디서 만들지 정한다
- [ ] 장르: `register`, `rename`, `reorder`, `deactivate`, `activate`
- [ ] Artist: `create`, `rename`, `updateProfile`, `changeGenres`
- [ ] Track: 생성 규칙, `updateInfo`, `replaceCredits`, `addPrice`, `hide`, `unhide`, `takeDown`, `restore`, 상태 불변식
- [ ] 컬렉션을 읽기 전용으로 내준다
- [ ] PR #8이 병합된 뒤 `git merge origin/main`, PR(리뷰어 upswp)

만들 때 살필 점:

- `replaceCredits`: Hibernate는 flush할 때 INSERT를 DELETE보다 먼저 내보낸다. 크레딧을 지우고 같은 `(role, displayName)`으로 다시 넣으면 유니크 제약에 걸린다. 남길 것은 남기고 바뀐 것만 넣고 빼는 방식이 안전하다.
- `@Getter`가 `credits`, `priceVersions`, `genres`를 수정 가능한 채로 내준다.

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

- 재생 자격의 키는 `MusicPlaybackEligibilityId`(`userId`, `trackId`)다. 키가 처음부터 채워져 있어 Spring Data `save()`가 `merge`를 탄다.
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
| Genre·Artist·Track | 6 | 45 | 4 | 3 | PR #8 승인 대기 |
| AudioVersion | 3 | 55 | 5 | 5 | 커밋함. PR 전 |
| Release | 2 | 20 | 1 | 1 | 커밋함. PR 전 |
| 재생 자격·허가 | 2 | 20 | 3 | 1 | 커밋함. PR 전 |

2026-12-24에 엔터티 12개에서 PostgreSQL DDL을 뽑아 `erd/services/content-service.dbml`과 대조했다. 13개 테이블 140개 컬럼의 이름과 NULL 여부, PK와 유니크의 컬럼 구성이 `music_artist_genre`만 빼고 일치한다. 타입과 PK 컬럼 순서의 차이는 "테이블 생성 방식"에 적었다.

## 구조를 옮길 때의 기준

- 값 객체는 `@Embeddable`에 검증하는 생성자를 둔다: `Isrc.java`, `MusicGenreCode.java`, `Money.java`
- 식별자는 UUID v7, 다른 애그리거트와 다른 서비스는 ID로만 참조한다: `MusicArtist.java`, `MusicTrack.java`
- 내부 엔터티는 `@ManyToOne(fetch = LAZY)`와 `mappedBy`로 잇는다. 지우는 것까지 전파할지는 ERD의 `[delete: cascade]`를 따른다
- nullable은 `erd/services/content-service.dbml`로 확인한다. `erd/09-music.dbml`에 잘못 붙어 있던 `not null` 12곳은 2026-12-24에 되돌렸다. 이 파일에서 다른 서비스의 테이블은 관계 컬럼만 둔 stub이므로 nullable은 소유 서비스의 DBML에서 본다
- DDL은 DB 없이 뽑을 수 있다. Hibernate `SchemaManagementToolCoordinator`에 PostgreSQL dialect와 `hibernate.boot.allow_jdbc_metadata_access=false`를 준다
- 복합 키는 `@EmbeddedId`로 두고 키 클래스는 `Serializable`과 `@EqualsAndHashCode`를 갖는다: `MusicReleaseTrackId.java`, `MusicPlaybackEligibilityId.java`
- 같은 값 객체를 컬럼 이름만 바꿔 다시 쓸 때는 `@AttributeOverride`를 쓴다: `MusicRelease.cover`, `MusicAudioVersion.source`
- 고치지 않는 기록에는 `@Immutable`을 붙인다: `MusicTrackPriceVersion.java`, `MusicRightsDeclaration.java`, `MusicPlaybackGrant.java`

## domain을 끝낸 뒤

- **테이블 생성 방식**: Flyway를 쓸지 `ddl-auto`를 쓸지 팀에서 정한다. 인덱스, CHECK, `music_artist_genre` PK, PostgreSQL enum 타입, 재생 허가의 월 단위 파티션이 이 결정에 묶여 있다. 2026-12-24 DDL 대조에서 나온 차이도 여기서 정한다. 길이 없는 `varchar` 9개(객체 키와 경로)가 `varchar(255)`로 나오고, 복합 PK의 컬럼 순서가 ERD와 다르다(`music_release_track`은 `disc_no, track_no, release_id`, `music_playback_eligibility`는 `track_id, user_id`).
- **DB 매핑 테스트**: cascade, `orphanRemoval`, 유니크 제약, 낙관적 잠금은 실제 PostgreSQL에서 확인한 적이 없다. 저장소를 만들 때 함께 넣는다.
- **저장소, application, API**: 활성 장르 코드 확인(BR-M22), 활동명 중복, 소유자 일치처럼 조회가 필요한 검증이 여기에 온다.
- **이벤트 발행**: outbox, inbox.
- **domain과 JPA 애노테이션**: `package-info.java`의 "ORM 저장 세부에 종속되지 않는다"를 어디까지로 볼지. PR #8 리뷰에 물어 두었다.
- **README 모듈 표**: v1.17 전체(서비스 8개, 테이블 74개) 반영.
- **브랜치 이름 규칙**: CONTRIBUTING(`<type>/<이슈번호>-<설명>`), 설계 원고의 2차 회의 규칙(`subart/content/music/feature/...`), 실제 브랜치(`contents/feature/...`)가 서로 다르다.

## 참고

- ERD: `../docs/versions/v1.17/erd/services/content-service.dbml`
- 애그리거트, 값 객체, enum: `../docs/versions/v1.17/source/설계자료/음악_ERD_애그리거트_정의.md` 5, 6, 7장
- 업무 규칙과 상태 전이: `../docs/versions/v1.17/source/설계자료/음악_기능_및_흐름_정의.md` 2장, 6장
- Money 규칙: `../docs/versions/v1.16/source/설계자료/Enum_VO_명세.md` V-08, V-09
