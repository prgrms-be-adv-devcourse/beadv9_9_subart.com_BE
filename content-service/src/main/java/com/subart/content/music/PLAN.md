# 음악 도메인 계획

content-service 음악 도메인을 기능 단위로 만들어 가는 계획이다. 2026-12-28 기준이며 단계가 끝날 때마다 고친다.

## 이번 목표

단계 4(트랙 등록·가격)를 마쳤다. 중점 목표는 가격의 정확성이었다. PR #61로 `dev`에 병합했다(`98ffa29`, 2026-12-28). 만든 것과 확인한 것은 "단계 4"의 "결과"에 있다.

음악은 여기서 멈춘다(2026-12-28 결정). 소설 도메인을 먼저 만든다. 만들다 만 음악 코드는 없다.

다시 시작할 때는 다음 단계와 그 중점 목표부터 정한다("정할 것"의 직접 33번). 추천은 음원 업로드이고, 중점 목표로는 처리 중 잠금의 정확성을 추천한다. 트랙을 바꾸는 요청이 한곳을 지나게 만들어 두었고, 잠그는 규칙도 정해 두었기 때문이다("처리 중의 잠금").

단계 3(아티스트 등록·수정·조회)은 PR #44로 `dev`에 병합했다(`e708a5f`, 2026-12-27). 병합한 뒤에 NUL 문자가 든 요청이 500이 되는 결함을 찾아 고치고, 아티스트 요청의 검증을 DTO로 모았다(이슈 #53, PR #55, `ba92164`, 2026-12-28).

단계 4부터 업무 규칙이 본격적으로 들어갔다. 트랙은 판매·소장·재생의 최소 단위이고(BR-M01) 가격, 게시 상태, 소유가 여기에 걸린다. 그래서 일하는 순서를 바꿨고(2026-12-27) 다음 단계도 같은 순서로 한다.

- 코드는 먼저 보고하고 검토가 끝난 뒤에 넣는다("진행 방식").
- 기능마다 무엇을 중점 목표로 두는지를 먼저 정한다("중점 목표").
- 그렇게 판단한 이유와 결과를 남긴다("판단 기록").

단계 4가 끝났다고 보는 기준:

| 기준 | 상태 |
| --- | --- |
| 중점 목표, 범위, 갈리는 규칙을 정했다 | 정했다("중점 목표", "단계 4", "정한 것") |
| 코드 초안을 조각마다 검토하고, 검토가 끝난 것만 넣었다 | domain, 가격 마이그레이션, 저장소와 서비스, 요청 검증과 컨트롤러, 제어 문자의 다섯 조각으로 나눠 검토했다 |
| 트랙의 등록, 수정, 조회, 가격 추가가 되고 어긋난 요청은 정해진 오류 코드로 거절한다 | 구현했다 |
| 가격의 불변식마다 위반을 거부하는 테스트가 있다 | 구현했다. 표는 "단계 4"의 "결과"에 있다 |
| `./gradlew build`와 CI가 통과한다 | 컨테이너를 쓰는 테스트 클래스 6개를 뺀 `./gradlew build`가 통과했고, 그 6개(94개 테스트)는 PostgreSQL 16에 붙여 통과했다. PostgreSQL 17 컨테이너를 쓰는 전체 빌드의 결과(CI)는 여기에 옮겨 적지 않았다 |
| 화면과 게이트웨이로 직접 불러 본다 | 아직. `/swagger-ui.html`(8082, 8080)에서 트랙과 아티스트 API를 불러 보는 일이 남았다 |

단계 3이 끝났다고 보는 기준:

| 기준 | 상태 |
| --- | --- |
| `GET /music/artists/{artistId}`가 아티스트를 돌려주고, 없으면 404를 공통 오류 형식과 음악 오류 코드로 낸다 | 구현했다 |
| `POST /music/artists`가 요청한 창작자의 아티스트를 만든다. 활동명 중복, 장르 4개 이상, 고를 수 없는 장르는 정해진 오류 코드로 거절한다 | 구현했다 |
| `PATCH /music/artists/{artistId}`가 소유자의 요청만 받고, 보낸 항목만 바꾼다 | 구현했다 |
| 아티스트의 불변식마다 위반 입력을 거부하는 테스트가 있다 | 구현했다. 표는 "단계 3"의 "불변식"에 있다 |
| 음악 domain의 상태는 애그리거트 루트의 메서드로만 바뀐다 | 점검했고 열린 여섯 곳을 막았다. 테스트로 남겼다("애그리거트 경계 점검") |
| `./gradlew build`와 CI가 통과한다 | CI의 `./gradlew build`는 통과했다. PR #44의 `5863254`(커밋 12개)다. 이 빌드의 통합 테스트는 PostgreSQL 17 컨테이너를 쓴다. 로컬 `./gradlew build`는 아직이다 |

요청한 창작자는 임시 헤더로 받고 창작자 확인은 임시 구현으로 둔다(2026-12-26 결정). 로그인 헤더와 user-service의 API가 정해지면 바꾼다. 바꿀 곳은 "단계 3"의 "나중에 바꿀 것"에 있다.

## 다음에 할 일

음악을 다시 시작할 때 위에서부터 한다. 괄호 안은 맡는 쪽이다.

1. **다음 단계와 그 중점 목표를 정한다**(직접). "정할 것"의 직접 33번이다. 추천은 음원 업로드다.
2. **Swagger 화면에서 아티스트와 트랙 API를 확인한다**(직접). `/swagger-ui.html`(8082, 8080).
3. **팀에서 정해지는 것을 반영한다**(정해지면 직접 알린다). 이슈 #39. 로그인 헤더, user-service의 창작자 확인 API, 가격 정책 버전을 주는 곳(policy-service), `aiDisclosure`에 숫자를 보내면 받아들이는 JSON 설정.
4. **ERD를 고친다**(맡김). `music_track.is_inst`, 가격의 제약과 복합 외래 키, 트리거를 설계 문서에 반영한다.
5. **음악의 소장 판매가 정산의 첫 범위에 없는 것을 맞춘다**(직접). 정산의 설계 문서(PR #52)는 회차 대여 판매만 다룬다. 구매 연동을 시작하기 전에 정산 담당자와 정한다.
6. **`dev` → `main` PR을 올릴지 정한다**("정할 것"의 직접 3번). 단계 4까지가 `dev`에 있다.

## 중점 목표

기능마다 "이 기능에서 무엇을 가장 지켜야 하는가"를 먼저 정하고, 설계와 테스트의 깊이를 거기에 맞춘다(2026-12-27). 모든 규칙을 같은 무게로 다루지 않는다. 정한 것과 이유는 "판단 기록"에 남긴다.

서비스 전체의 기준은 설계 문서 `음악_서비스_고도화_정의`에 있다. 한 줄로는 "한 번 산 곡은 서버가 바빠도 끊김 없이, 산 사람만, 창작자가 보낸 소리 그대로 듣는다"이고, 음악은 재생 연속성(G1)과 권한 정확성(G2)을 함께 앞세운다.

| 보장 | 한 문장 | 맡는 기능 |
| --- | --- | --- |
| G1 재생 연속성 | API 서버가 과부하·장애여도 이미 시작한 재생은 끊기지 않는다 | 재생 |
| G2 권한 정확성 | 소장자, 창작자 본인, 검토 중인 관리자만 전곡을 듣는다 | 재생. 판단의 바탕은 트랙의 게시 상태와 재생 자격이다 |
| G3 소리 일관성 | 올린 소리를 바꾸지 않으면서 곡마다 음량이 튀지 않게 들린다 | 음원 업로드 |
| G4 업로드 안전성 | 악성·손상·거대 파일이 서비스를 망가뜨리지 않는다 | 음원 업로드 |
| G5 거래 정확성 | 구매·환불·정산이 틀리지 않는다 | 가격 설정, 구매 연동, 재생 자격 |
| G6 권리 보호 | 남의 곡·신탁 곡이 팔리는 사고를 줄인다 | 권리 확인, 음원 업로드, 신고·테이크다운 |

지금까지 만든 것은 이 보장들의 바탕이다. 테이블과 제약(단계 1), 조회의 틀(단계 2), 쓰기 API의 틀과 소유자 확인·오류 코드(단계 3), 상태가 애그리거트 루트로만 바뀐다는 것(애그리거트 경계 점검)이다.

**단계 4(트랙 등록·가격)의 중점 목표는 가격의 정확성이다**(2026-12-27 결정). 동시 변경의 정합성은 그것을 검증하는 방법으로 쓴다.

한 번 정한 가격은 바뀌지 않고, 트랙의 현재 가격은 언제나 그 트랙의 가격 하나이며, 주문은 어느 시점에 읽어도 버전과 금액이 맞는 한 쌍을 가져간다.

견준 후보는 넷이다.

| 후보 | 무엇을 지키나 | 닿는 보장 | 중점에 두면 깊게 하는 것 |
| --- | --- | --- | --- |
| 가격의 정확성 | 한 번 정한 가격 버전은 바뀌지 않는다. 지금 가격은 언제나 하나다. 주문은 가격 버전의 식별자와 금액을 그대로 가져간다(BR-M06) | G5 | 가격 버전을 고치거나 지울 길이 없다는 것을 domain, JPA, DB에서 겹쳐 막고 테스트로 보인다. 금액의 자릿수와 하한·상한 |
| 동시 변경의 정합성 | 같은 트랙에 수정이나 가격 변경이 겹쳐도 하나만 확정되고, 나머지는 알 수 있게 실패한다 | G5 | 낙관적 잠금, 유일 조건, 같은 요청을 동시에 여러 건 보내는 확인 |
| 소유와 권리의 경계 | 트랙의 소유 창작자는 대표 아티스트의 소유자와 같고, 소유자만 바꾼다. 권리는 창작자에게 있다(POL-06) | G6의 바탕 | 소유자 확인, 남의 아티스트로 트랙을 만드는 요청의 거절, AI 표시(BR-M20) |
| 게시 상태의 정확성 | 공개 상태의 트랙에는 음원과 가격이 있다. 허용된 전이만 일어난다 | G2의 바탕 | 상태 전이와 상태 불변식. 범위의 초안에서는 단계 4의 트랙이 DRAFT뿐이라 발매 단계의 일이 된다 |

돈이 걸리는 값이 단계 4에서 처음 생기고, 뒤의 주문과 정산이 이 값을 그대로 가져가기 때문에 가격의 정확성을 골랐다. 틀린 금액은 다른 서비스로 복사된 뒤에는 고치기 어렵다. 소유의 경계는 단계 3에서 잡은 틀을 그대로 쓰고, 게시 상태는 발매 기능이 생길 때 중점이 된다.

## 정할 것

### 직접 정할 것

| 번호 | 항목 | 언제까지 | 정하지 않으면 |
| --- | --- | --- | --- |
| 2 | 이슈 #14(기본 API 상위)를 닫을지. 하위 이슈 #15, #21은 닫혔고 완료 조건의 `/swagger-ui.html` 확인이 남았다 | 정해지는 대로 | 열어 둔다 |
| 3 | `dev` → `main` PR을 언제 올릴지. 올리는 주기와 사람은 팀에서 정하지 않기로 했다(#29). 단계 4까지가 `dev`에 있고 `main`에는 음악 API가 없다 | 정해지는 대로 | 올리지 않고 둔다 |
| 4 | `music_playback_grant` 파티션을 넣을지 다시 본다 | 재생 기능 전 | 넣지 않은 채로 간다 |
| 7 | 이미지를 응답에서 객체 키로 줄지 URL로 줄지. 지금은 저장된 키를 그대로 싣는다. ERD의 설명은 CDN 주소와 키로 URL을 만든다는 것이다. 요청에서는 키를 받지 않게 했다 | 이미지 업로드 기능 전 | 키를 그대로 준다 |
| 10 | 변환 워커의 언어. 다른 모듈, 다른 이미지로 두는 것은 정했다(2026-12-26). 초안은 이 저장소의 Java 모듈이고 다른 안은 Python이다 | 음원 업로드 기능 전 | Java 모듈로 간다 |
| 11 | outbox 릴레이 방식. 초안은 content-service 안의 스케줄러가 outbox를 읽어 Kafka로 보내는 것이다. 다른 안은 DB 변경 로그를 읽는 도구(Debezium)다 | 첫 이벤트 발행 전 | 스케줄러로 간다 |
| 12 | 파일 도착을 아는 방법. 초안은 화면이 완료 API를 부르고 서버가 버킷을 확인하는 것이다. 설계 문서는 버킷 이벤트다 | 음원 업로드 기능 전 | 완료 API로 간다 |
| 14 | 처리 상태를 화면에 알리는 방법. 초안은 상태 조회 API를 주기적으로 부르는 것이다. 다른 안은 SSE, WebSocket이다 | 음원 업로드 기능 전 | 주기적으로 조회한다 |
| 15 | S3 SDK. 초안은 AWS SDK for Java 2.x를 직접 쓰는 것이다. Spring Cloud AWS는 Boot 4.2, Cloud 2026.0 조합에서 되는지 확인하지 못했다 | 첫 업로드 URL 발급 전 | SDK를 직접 쓴다 |
| 17 | `spring.jpa.open-in-view`를 끌지. 지금은 기본값(켜짐)이라 서버가 뜰 때 경고가 나온다. 켜 두면 응답을 다 만들 때까지 DB 연결을 붙잡는다. 조회 서비스는 트랜잭션 안에서 View로 바꿔 돌려주므로 꺼도 지금 코드에는 영향이 없다. 단계 3은 켠 채로 만들었다 | 정해지는 대로 | 켜 둔 채로 간다 |
| 18 | 통합 테스트의 PostgreSQL 컨테이너를 한곳으로 뺄지. 지금은 `MusicSchemaMigrationTest`, `MusicGenreApiTest`, `MusicArtistApiTest`, `MusicTrackApiTest`, `MusicTrackPersistenceTest`, `MusicTrackPriceIntegrityTest`의 여섯이 각자 띄운다. 테스트 클래스가 늘수록 빌드가 느려진다 | 다음 단계를 시작하기 전 | 각자 띄운다 |
| 22 | 장르만 바꾸면 `music_artist.updated_at`이 바뀌지 않는다(실제 DB에서 확인했다). `@UpdateTimestamp`는 아티스트의 줄이 바뀔 때만 움직인다. 지금 응답에는 이 값이 없다 | 수정 시각을 응답이나 정렬에 쓰기 전 | 그대로 둔다 |
| 23 | 활동명에 받을 글자. 보이는 글자가 하나도 없는 이름은 받지 않기로 했다(2026-12-27). 남은 것은 셋이다. 앞뒤 공백을 자를지(지금은 자르지 않아서 `"새벽 라디오"`와 `" 새벽 라디오"`가 다른 이름이다). 줄바꿈이나 탭이 든 이름을 받을지(지금은 등록과 수정이 모두 받는다. 그 밖의 제어 문자는 2026-12-28부터 거절한다). 트랙의 제목과 크레딧의 표기 이름도 같다. 보이는 글자 사이에 섞인 보이지 않는 글자를 지울지. 지금은 받은 그대로 둬서 `"새벽"`과 폭 없는 공백(U+200B)이 붙은 `"새벽"`이 화면에서는 같아 보이는 다른 이름이 된다 | 활동명이 화면에 나가기 전 | 지금대로 받는다 |
| 30 | 발매된 트랙에서 고칠 수 있는 항목. 설계 문서에 없다. 지금은 발매하는 기능이 없어 트랙이 DRAFT로만 있으므로 걸리지 않는다. 청소년 유해 표시는 발매 조건(BR-M02)이라 발매 뒤에 켜면 조건이 깨진다 | 발매 단계 전 | 막지 않은 채로 둔다 |
| 32 | 처리 중 잠금의 예외와 푸는 방법. 트랙 전체를 잠그기로 했다(2026-12-27). 남은 것은 셋이다. 판매 중지와 관리자 게시 중단은 처리 중에도 되게 할지(추천은 되게 한다), `UPLOADED`에서 `FAILED`로 가는 전이를 더할지(추천은 더한다), 업로드를 하다가 그만둔 트랙을 언제 풀지 | 음원 업로드 단계의 설계 전 | 추천대로 간다. 업로드 주소가 만료되면 푼다 |
| 33 | 다음 단계와 그 중점 목표. 추천은 음원 업로드이고 중점 목표는 처리 중 잠금의 정확성이다. 범위는 업로드 주소 발급부터 도착 확인까지로 두고 변환은 그다음으로 미룬다 | 음악을 다시 시작할 때 | 시작하지 않는다 |
| 34 | 로컬에서 S3를 대신할 도구. 설계 문서의 MinIO는 무료 이미지의 배포가 멈췄다. 추천은 SeaweedFS를 먼저 시험하는 것이다. 아직 시험하지 않았다 | 음원 업로드 단계의 설계 때 | SeaweedFS부터 시험한다 |
| 35 | 음악 검색을 무엇으로 할지. 설계 문서 v1.17은 `pg_trgm`으로 제목과 활동명을 찾고 Elasticsearch는 보류다. 소개를 색인에서 빼는 결정(2026-12-27)은 Elasticsearch를 쓴다고 보고 한 것이다 | 검색 기능 전 | 설계 문서대로 간다 |

### 팀과 정할 것

같은 목록을 이슈 #39에 올렸다(2026-12-26). 로그인 헤더와 리뷰 규칙은 아직 정해지지 않았다. 창작자 확인 API의 요청은 #39에 댓글로 더한다.

| 항목 | 언제까지 | 누구와 |
| --- | --- | --- |
| `dev`로 가는 PR의 리뷰 규칙. CONTRIBUTING은 "리뷰어 1명 이상의 승인 뒤 병합"인데 리뷰가 달린 PR이 아직 없다(#29에 남은 것) | 다음 팀 회의 | 팀 |
| 금액 타입을 각 서비스 코드에 언제 반영할지. 결정은 `BigDecimal`, `numeric(19,2)`다(2026-12-25). 정산은 반영했다(이슈 #45, PR #50, 2026-12-28). 자릿수 상수와 자릿수를 맞추는 규칙은 `common`의 `Amounts`에 있다(PR #60). 주문이 남았다 | 주문과 값을 주고받기 전 | 주문 담당자 |
| 음악의 소장 판매를 정산이 언제부터 다룰지. 정산의 첫 범위(PR #52)에는 회차 대여 판매만 있다 | 구매 연동 전 | 정산 담당자 |
| JSON의 enum 항목에 숫자를 보내면 받아들이는 것. `"aiDisclosure": 0`이 첫 번째 값(`DECLARED_AI`)이 된다. 막으려면 content-service 전체의 설정을 바꿔야 해서 웹소설에도 걸린다 | 정해지는 대로 | 웹소설 담당자 |
| 로그인 사용자 헤더 이름과 게이트웨이의 로그인 확인. 로그인 세션은 Redis에 두지 않기로 했다(팀 회의). 무엇으로 확인하는지는 이 문서에 아직 없다. 넘기는 값이 회원 식별자인지 창작자 식별자인지도 정해야 한다. 음악은 소유 창작자(user-service의 `creators.id`)가 필요하다. 로그인 방식은 JWT가 유력하지만 정해지지 않았다(2026-12-26). 정해질 때까지 음악은 임시 헤더(`creatorId`)를 쓴다 | 정해지는 대로 | user-service 담당자 |
| 로그인 세션을 Redis에 두지 않기로 한 것을 문서에 반영하는 일. 아직 Redis 세션으로 적힌 곳: 저장소 README의 Redis 설명(`auth:session`, 게이트웨이의 세션 검증), user-service의 `infrastructure/package-info.java`(POL-25), 설계 문서 v1.17의 음악 기능 정의 3장 머리말과 음악 서버 구조도, user-service ERD의 OAuth 계정 설명 | 로그인 방식이 정해지는 대로. content-service는 바뀌는 것이 없어 미뤘다(2026-12-26) | user-service 담당자 |
| user-service의 창작자 확인 API. 아티스트 등록은 요청자가 창작자인지 알아야 한다. 제공될 때까지 음악은 임시 구현을 쓰고, 제공되면 그 계약에 맞춘다 | 정해지는 대로(회의에서 요청한다) | user-service 담당자 |
| 공통 오류 응답(`common`)과 Flyway 규칙을 다른 서비스에도 쓸지. 정산은 #31에서 #20의 방식(Flyway, `validate`, Testcontainers, enum은 `varchar(255)`와 CHECK)을 따르기로 했다. 오류 응답은 아직 content-service만 쓴다 | 다른 서비스가 첫 API나 테이블을 만들기 전 | 팀 |
| 목록 응답의 모양(쪽 번호, 전체 개수). 저장소 인터페이스에서 `Page`, `Pageable`은 필요하면 쓰기로 했다(2026-12-26). 응답으로 내보내는 모양은 정하지 않았다 | 쪽을 나누는 첫 목록 API 전 | 팀 |
| domain 엔터티의 JPA 애노테이션 범위(PR #8, #13의 리뷰 항목) | 정해지는 대로 | 팀 |
| Kafka의 토픽 이름, 메시지 형식, 이벤트 식별자 규칙. 음악은 Kafka를 쓰기로 했다(2026-12-26). 다른 서비스와 주고받는 이벤트는 같은 규칙이어야 한다 | 첫 이벤트 발행 전 | 팀 |
| Kafka를 로컬과 CI에서 띄우는 방법(docker-compose, 테스트) | 첫 이벤트 발행 전 | 팀 |

## 지금 상태

| 항목 | 상태 |
| --- | --- |
| `dev` | 기본 브랜치. `a6cc133`(2026-12-28, PR #52 병합). 음악 엔터티, 마이그레이션 다섯 개와 Flyway 설정, API 모델, 장르 조회 API, 아티스트 등록·수정·조회 API, 트랙 등록·수정·조회·가격 API와 게이트웨이 라우트, OpenAPI 설정, `common`(공통 오류 응답, `UuidV7`, `Amounts`), 이 문서가 있다. 정산 엔터티와 설계 문서, 결제를 합친 주문 골격도 들어와 있다 |
| `main` | `6d6c779`. `dev` → `main` PR로만 바뀐다. 강사 리뷰는 그 PR에서만 받는다 |
| 이슈 #20 | 닫힘. 테이블 생성 방식(단계 1). PR #34로 병합했다 |
| PR #34 | 병합(`f11fb22`). 단계 1. 기준 마이그레이션, 장르 15개, Flyway와 `validate` 설정, 이름 검사, 매핑 테스트, README |
| PR #33 | 병합(`d45a371`). 이 문서의 갱신(#32) |
| PR #36 | 병합(`d20d4b3`). API 모델의 기본 틀(#35). 타입 61개와 변환 테스트 |
| PR #38 | 병합(`6008327`). 미리듣기 구간의 반려 사유(#37) |
| PR #40 | 병합(`d3148dd`). 장르 조회(#24). 8082, 8080, `/swagger-ui.html`에서 직접 확인했다 |
| PR #42 | 병합(`b466a59`). 이 문서의 갱신(#41). 단계 2 완료, 단계 3의 계획과 결정 |
| 이슈 #43, PR #44 | 병합(`e708a5f`). 아티스트 등록·수정·조회(단계 3)와 그 불변식, 애그리거트 경계 점검. 번호와 불변식의 요약은 이슈 #23의 댓글에 남겼다 |
| 이슈 #46, PR #47 | 병합했다(`84473f5`, 2026-12-28). 이 문서의 갱신. 단계 3의 검증 결과와 단계 4의 설계 준비 |
| 이슈 #53, PR #55 | 병합(`ba92164`, 2026-12-28). `4d989dd`는 활동명, 소개, 장르 코드의 NUL 문자를 400으로 거절한다. `8e5346e`는 아티스트 요청의 형식 검증을 DTO로 모은다("단계 3"의 "요청 검증 강화") |
| 이슈 #54, PR #61 | 병합(`98ffa29`, 2026-12-28). 트랙 등록·수정·조회·가격(단계 4), 가격을 지키는 DB 제약과 트리거, 연주곡 표시, 제어 문자 거절 |
| PR #58, PR #60 | 병합(`f68e3cd`, `e89a43d`, 2026-12-28). `UuidV7`과 금액의 자릿수 규칙을 `common`으로 옮겼다. `Money`는 content의 domain에 그대로 있다 |
| PR #49, #50, #52 | 병합(`a24fb79`, `1c65f4b`, `a6cc133`, 2026-12-28). 다른 도메인의 것이다. 결제를 order-service로 합치고 payment-service를 없앴다. 정산의 금액을 `BigDecimal`로 바꿨다. 정산의 ERD와 설계 문서를 더했다 |
| 이슈 #39 | 팀 공유. 알릴 것과 팀이 함께 정할 것을 적었다 |
| 이슈 #3 | 음악 엔터티 상위 이슈. 하위 이슈 #20이 닫혔다 |
| 이슈 #14 | 기본 API 상위 이슈. 하위 이슈가 모두 닫혔다. 닫을지는 "정할 것"에 있다 |
| 닫힌 이슈 | #21(공통 오류 응답, PR #22), #25(이 문서, PR #26), #6(불변식. 목록은 #23 본문으로 옮겼다), #20, #24, #32, #35, #37(2026-12-26의 병합으로 닫혔다), #41(PR #42의 병합으로 닫혔다) |
| 설계 문서 | docs v1.17. 2026-12-25에 음악 enum 컬럼을 `varchar(255)`와 CHECK로 바꾸고, 모든 서비스의 금액 컬럼을 `numeric(19,2)`로 맞췄다. 2026-12-26에 ERD를 엔터티 매핑에 맞추고(객체 키·경로 컬럼 9개 `varchar(255)`, `music_artist_genre`는 유니크), 엔터티의 enum과 DB의 CHECK가 다른 것이라는 설명을 원칙에 적었다. 개인 노션에 반영했다 |

## 진행 방식

기능 하나마다 팩토리·불변식, 저장소, 서비스, 컨트롤러, 테스트를 끝낸다(2026-12-25 결정). 처음에는 domain 계층을 모두 끝낸 뒤 API로 가려 했다. 바꾼 이유는 둘이다.

- 엔터티에 공개 생성자, 팩토리, 세터가 없어서 쓰기 API는 그 애그리거트의 팩토리가 있어야 만들 수 있다.
- 애그리거트 7개의 규칙을 한꺼번에 쓰면 실제 요청과 저장으로 확인하지 못한 채 쌓이고, 다른 서비스는 그동안 API 계약을 기다린다.

역할. 무엇을 만들지, 어떤 규칙을 둘지, 기능에서 무엇을 중점에 둘지는 직접 정한다. 코드는 초안을 맡기고 직접 검토한다.

2026-12-27부터 모든 코드는 보고와 검토를 거친 뒤에 저장소에 넣는다. 팩토리, 행위 메서드, 불변식도 같다. 2026-12-26에는 맡긴 초안만 먼저 보기로 했고, 단계 3은 마무리를 먼저 하고 PR에서 검토했다. 단계 4부터는 업무 규칙이 본격적으로 들어가므로 그렇게 하지 않는다. 기능 하나의 순서는 이렇다.

1. 중점 목표와 범위를 정한다(직접).
2. 설계를 보고한다. 규칙·불변식의 표(지키는 곳, 어긋났을 때의 오류, 테스트), 오류 코드, API 계약, 판단이 갈리는 곳의 대안이다. 코드는 없다.
3. 코드 초안을 보고한다. domain부터 파일별로 보고, 검토에서 나온 것을 고친다.
4. 검토가 끝난 코드를 넣고 검증한다. 테스트, 규칙을 일부러 깨 보기, 서버를 띄워 요청 보내기.
5. 기록한다. 판단과 이유는 "판단 기록"에, 변경의 이유와 검증은 이슈와 커밋에 남긴다.

새 테스트는 모두 `ArtistRequestValidationTest`처럼 쓴다. JUnit의 `Assertions`를 쓰고 단순하게 둔다(2026-12-27). 값을 직접 넣어 객체를 만들고 결과를 본다. 리플렉션이나 여러 겹의 보조 메서드를 쓰지 않는다. 이미 있는 AssertJ 테스트는 그대로 둔다.

브랜치 흐름은 2026-12-25에 바뀌었다(이슈 #29, PR #30). 기본 브랜치는 `dev`다. 작업 브랜치는 최신 `dev`에서 만들고 PR은 `dev`로 올린다. `main`에는 `dev` → `main` PR만 올리고 강사 리뷰는 그 PR에서만 받는다. PR 본문의 `close #번호`는 `dev`에 병합될 때 이슈를 닫는다.

## 단계

| 단계 | 할 일 | 이슈 | 먼저 필요한 것 |
| --- | --- | --- | --- |
| 0 | 올려 둔 것 마무리 | #21, #25(둘 다 닫힘) | 없음 |
| 1 | 테이블 만들기 | #20(닫힘) | 없음. PR #34로 병합했다 |
| 2 | 장르 조회 `GET /music/genres` | #24(닫힘) | 없음. PR #40으로 병합했다 |
| 3 | 아티스트 등록·수정·조회 | #43, PR #44 | 없음. PR #44로 병합했다. Swagger 확인이 남았다 |
| 4 | 트랙 등록·가격 | #54, PR #61 | 없음. PR #61로 병합했다(2026-12-28). Swagger 확인이 남았다 |
| 5 이후 | 장르 관리(관리자), 릴리스·발매, 음원 업로드, 재생, 구매 연동 | 시작할 때 만든다 | 외부 저장소, 주문 서비스 계약 |

단계 4까지 마치고 멈췄다(2026-12-28). 단계 5 이후는 순서만 적어 둔다. 무엇을 먼저 할지는 "정할 것"의 직접 33번이다.

### 단계 0. 올려 둔 것 마무리

- [x] 공통 오류 응답(PR #22)을 `dev`에 병합했다(2026-12-25, `c50c948`). 이슈 #21이 닫혔다
- [x] 이 문서(PR #26)를 `dev`에 병합했다(`9a89ffa`). 이슈 #25가 닫혔다. 처음에는 `main`으로 올렸고 브랜치 흐름이 바뀌어 병합 대상을 `dev`로 바꿨다
- [x] 이슈 정리: #6을 닫았고, 음악 API 상위 이슈 #23과 장르 조회 이슈 #24를 만들었다
- [x] 불변식 브랜치(`contents/feature/6-music-invariants`)를 로컬과 원격에서 지웠다(2026-12-25). 이 문서의 이전 커밋은 문서 브랜치로 옮겼다
- [x] 이슈 #20, #24에 2026-12-25에 정한 것을 댓글로 남겼다
- [x] 금액 타입(`BigDecimal`, `numeric(19,2)`)을 팀에 알렸다(이슈 #39). `dev`의 정산 엔터티는 금액 필드 8개가 `long`이다
- [x] 병합이 끝난 원격 브랜치 `common/feature/21-error-response`, `contents/docs/25-music-plan`을 지웠다(2026-12-26)

### 단계 1. 테이블 만들기 (#20)

PR #34로 `dev`에 병합했다(2026-12-26, `f11fb22`). 결정과 이유는 이슈 #20 본문과 각 커밋 메시지에 있다.

먼저 한 이유: `validate`를 켜면 서버가 뜰 때 엔터티 12개의 테이블이 모두 있어야 한다. 테이블을 기능마다 나눠 만들 수 없으므로 첫 마이그레이션에 음악 테이블 13개를 한 번에 넣었다. 저장하거나 조회하는 모든 기능이 이 단계를 기다린다.

- [x] 의존성: `spring-boot-starter-flyway`, `flyway-database-postgresql`. 테스트에 `spring-boot-testcontainers`, `testcontainers-junit-jupiter`, `testcontainers-postgresql`. 버전은 Boot BOM이 정한다(`ce2c768`, `9e0d143`)
- [x] `config-repo/content-service.yml`에 `spring.jpa.hibernate.ddl-auto: validate`(`ce2c768`)와 `spring.flyway.validate-migration-naming: true`(`e000776`)
- [x] `V20261225_1__music_baseline.sql`: 음악 테이블 13개, CHECK 41개, FK 22개. 출발점은 docs v1.17의 DDL 초안이고 엔터티 매핑에 맞췄다(`2827e6c`, `0923bcd`)
- [x] `V20261225_2__music_genre_seed.sql`: 장르 15개(`9331d95`)
- [x] 매핑 테스트 `MusicSchemaMigrationTest`(`9e0d143`): Testcontainers PostgreSQL 17에 Flyway를 적용하고 `validate`로 뜨는지, 폴더의 SQL 파일이 모두 적용됐는지, CHECK 허용값과 Java enum 값이 같은지, 장르 15개가 들어 있는지 본다. 루트 7개의 저장·조회는 넣지 않았다. 엔터티에 팩토리가 없어 테스트에서 객체를 만들 수 없기 때문이다. 기능마다 저장소를 만들 때 넣는다
- [x] README에 "DB 테이블" 절을 더하고 "첫 엔터티를 만들기 전에 정할 것"을 고쳤다. 로컬 DB를 다시 만드는 방법도 적었다(`83609f2`)
- [x] CI 빌드 통과(`83609f2`, `e000776`. 2026-12-26). 매핑 테스트가 처음 실행된 곳이다
- [ ] Docker를 켠 로컬 `./gradlew build`. 서버를 다시 띄워 `flyway_schema_history` 세 줄과 장르 15줄을 본다. 세 번째 줄은 미리듣기 구간의 반려 사유다
- [x] `dev`에 병합했다(`f11fb22`). #20이 닫혔다
- [x] 다른 서비스 담당자에게 규칙(파일 이름, `validate`를 켜는 곳, 이름 검사, 테스트용 DB, 빌드에 Docker가 필요한 것)을 알렸다(이슈 #39)

SQL은 제안대로 썼다.

- `music_playback_grant`의 월 단위 파티션은 넣지 않았다. 재생 기능을 만들기 전에 다시 정한다.
- `outOfOrder`는 켜지 않았다. 파일 번호의 순서가 뒤바뀌면 로컬 DB를 다시 만든다.
- FK는 모두 DDL 초안대로 `DEFERRABLE INITIALLY IMMEDIATE`다. `music_track.current_price_version_id`도 같다. 기본이 즉시 검사라서 "저장한 뒤에 가리킨다"는 순서 규칙을 그대로 지킨다.
- 범위는 음악 테이블 13개다. 웹소설 테이블은 담당자가 자기 파일로 추가한다.

SQL은 엔터티 매핑을 따른다(2026-12-26 결정). 설계와 엔터티가 다른 곳은 엔터티에 맞췄다.

- 객체 키와 경로 컬럼 9개는 길이 없는 `varchar`가 아니라 `varchar(255)`다.
- `music_artist_genre`는 PK 대신 `(artist_id, genre_code)` 유니크를 갖는다. `genre_code`의 NOT NULL은 남겼다.
- 설계 문서의 ERD도 같은 모양으로 고쳤다.

enum 컬럼의 CHECK에 대해 적어 둔다. 엔터티의 enum(Java)과 DB의 CHECK는 서로 다른 것이다. Java enum은 애플리케이션 코드 안의 타입일 뿐이고 DB에는 상수의 이름이 문자열로 들어간다. CHECK는 애플리케이션 밖에서 들어오는 쓰기(직접 실행하는 SQL, 마이그레이션·보정 스크립트, 다른 클라이언트)를 DB가 막으려고 따로 둔다. 같은 목록이 두 곳에 있으므로 Java enum을 바꾸면 새 마이그레이션에서 CHECK도 고친다.

장르 초기 목록은 마이그레이션으로 넣는다(2026-12-25 결정). 마이그레이션으로 넣는 것은 처음 한 번뿐이다. 그 뒤의 추가, 이름 변경, 순서 변경, 활성 전환은 관리자 API(F-M19의 `POST /admin/music/genres`, `PATCH /admin/music/genres/{code}`)로 해야 하므로, 이 API를 단계 5 이후에 만든다. 그때까지 목록을 바꿀 일이 생기면 새 마이그레이션 파일을 추가한다.

장르 초기 목록(2026-12-25 확정):

| 코드 | 이름 | 순서 |
| --- | --- | --- |
| `indie_rock` | 인디 록 | 10 |
| `indie_pop` | 인디 팝 | 20 |
| `folk` | 포크 | 30 |
| `rock` | 록 | 40 |
| `pop` | 팝 | 50 |
| `ballad` | 발라드 | 60 |
| `rnb_soul` | R&B·소울 | 70 |
| `hiphop` | 힙합 | 80 |
| `electronic` | 일렉트로닉 | 90 |
| `ambient` | 앰비언트 | 100 |
| `jazz` | 재즈 | 110 |
| `classical` | 클래식 | 120 |
| `gugak` | 국악 | 130 |
| `ost` | OST | 140 |
| `etc` | 기타 | 990 |

검증:

- SQL 두 파일은 PostgreSQL 16에 적용했고, 프로젝트와 같은 Hibernate 7.4.15 jar로 돌린 `validate`가 통과했다.
- 기준 파일까지는 로컬에서 서버를 띄워 Flyway가 적용하는 것을 확인했다(2026-12-26).
- Flyway와 Testcontainers가 실제로 도는 것은 CI 빌드(`83609f2`, `e000776`)로 확인했다. 로컬에서는 Docker를 켜고 `./gradlew build`로 본다.
- 장르 파일과 이름 검사 설정은 아직 서버로 띄워 보지 않았다.

### 단계 2. 장르 조회 `GET /music/genres`

이슈는 #24(상위 #23)다. #34와 #36이 병합된 `dev`(`d45a371`)에서 `contents/feature/24-music-genres` 브랜치를 만들어 구현했고, PR #40으로 `dev`에 병합했다(2026-12-26, `d3148dd`). #24가 닫혔다. 조회만 있어서 팩토리가 필요 없다. 뒤의 기능이 따를 저장소, 서비스, 컨트롤러, 테스트의 틀을 여기서 잡는다.

API: `GET /music/genres`. 비회원도 부를 수 있다. 활성 장르만 순서대로 돌려준다(F-M19).

위에서부터 한다.

- [x] 응답 모양을 정했다(2026-12-25). 감싸지 않은 JSON 배열이고 필드는 `code`, `name`, `sortOrder`다. 엔터티의 `displayName`을 `name`으로 내보낸다
- [x] 저장소의 모양을 정했다(2026-12-26). 어댑터 형태다. 틀은 아래에 있다
- [x] domain: `MusicGenreRepository.findActiveInDisplayOrder`(`ad2f172`)
- [x] infrastructure: `infrastructure.persistence`의 `MusicGenreJpaRepository`와 `MusicGenreRepositoryAdapter`. 두 타입은 패키지 안에서만 보인다
- [x] application: `MusicGenreQueryService.findActiveGenres`. 읽기 전용 트랜잭션에서 엔터티를 `MusicGenreView.from`으로 바꾼다
- [x] presentation: `MusicGenreController`. View를 `GenreResponse.from`으로 바꾼다. OpenAPI 애너테이션은 `HealthController`의 모양을 따랐다
- [x] 테스트: `MusicGenreApiTest` 하나로 컨트롤러에서 DB까지 본다. 저장소, 서비스, 컨트롤러를 따로 두지 않았다. PostgreSQL 컨테이너 설정은 한곳으로 빼지 않았다("정할 것"의 직접 18번)
- [x] 게이트웨이 라우트 `content-music-route`: `/music/**`, `/admin/music/**`. `/internal/music/**`은 넣지 않았다. 기존 `content-route`에 덧붙이지 않고 새로 만들었다(`f5a1d2e`)
- [x] 서버를 띄워 8082와 8080에서 응답을 보고, `/swagger-ui.html`에 보이는지 확인했다(2026-12-26, 직접)
- [x] CI 빌드 통과(PR #40, `7a0158f`). `MusicGenreApiTest`가 처음 실행된 곳이다

구현하면서 정한 것(2026-12-26 검토):

- 저장소 구현은 `infrastructure` 바로 아래가 아니라 `infrastructure.persistence`에 둔다. 메시징, 파일 저장소 같은 다른 어댑터와 섞이지 않게 한다.
- 쿼리는 JPQL로 적는다. 필드 이름이 `isActive`라서 메서드 이름으로 만들면 `findByIsActiveTrueOrderBySortOrderAscCodeAsc`가 된다.
- 표시 순서가 같으면 코드 순서로 돌려준다. 결과가 늘 같게 하려는 것이다.
- 활성 장르가 없으면 404가 아니라 빈 배열이다.

확인한 것: 본 코드를 실제 Spring Boot 4.2.0 컨텍스트로 띄워 PostgreSQL 16에 붙이고 `GET /music/genres`를 HTTP로 불러 11가지를 봤다. 마이그레이션은 `psql`로 적용했고 Lombok과 swagger 애너테이션은 대역을 썼다.

저장소의 틀(2026-12-26 결정). 뒤의 기능이 같은 모양을 따른다. 장르 조회에서 이 이름대로 만들었다.

| 위치 | 타입 | 역할 |
| --- | --- | --- |
| domain | `MusicGenreRepository`(인터페이스) | application이 쓰는 조회·저장 메서드. application은 이것만 안다. 쪽을 나눌 때는 필요하면 `Page`, `Pageable`을 쓴다 |
| infrastructure.persistence | `MusicGenreJpaRepository`(Spring Data JPA 인터페이스) | 쿼리 |
| infrastructure.persistence | `MusicGenreRepositoryAdapter` | domain 인터페이스를 구현하고 JPA 저장소에 넘긴다 |

- 이유: 의존 방향(presentation → application → domain)을 지키고, domain과 application이 infrastructure의 기술(Spring Data JPA)에 묶이지 않게 한다. infrastructure의 `package-info.java`도 "application·domain이 정의한 인터페이스를 구현한다"고 적고 있다. 테스트에서는 인터페이스의 대역을 쓸 수 있다.
- 치르는 값: 기능마다 타입이 하나씩 더 생긴다.
- 어댑터는 엔터티를 받고 돌려준다(2026-12-26 결정). 엔터티가 이미 JPA 매핑을 갖고 있으므로 영속용 모델을 따로 두지 않는다.

요청에서 응답까지의 틀(2026-12-26 결정). 뒤의 기능이 같은 모양을 따른다.

`RequestDto → Command → 저장소 메서드 → Info 또는 View → ResponseDto`

| 타입 | 계층 | 하는 일 |
| --- | --- | --- |
| RequestDto | presentation | HTTP 요청 본문. 입력 형식을 검증한다 |
| Command | application | 유스케이스의 입력. presentation이 RequestDto에서 만든다 |
| 저장소 메서드 | domain(인터페이스), infrastructure(어댑터) | 엔터티를 받고 돌려준다 |
| Info 또는 View | application | 유스케이스의 출력. presentation은 엔터티 대신 이것을 받는다 |
| ResponseDto | presentation | HTTP 응답. presentation이 Info나 View에서 만든다 |

- 쓰기에서는 Command와 저장소 메서드 사이에서 domain의 팩토리와 행위 메서드가 규칙을 검사한다.
- Info와 View를 나누는 기준은 초안대로다. 쓰기의 결과는 Info, 조회의 결과는 View다(API 모델을 초안대로 병합했다).
- 장르 조회는 입력이 없어 Command를 두지 않는다. 저장소가 돌려준 `MusicGenre` 목록을 서비스가 View로 바꾸고, 컨트롤러가 응답 DTO(`code`, `name`, `sortOrder`)로 바꾼다.

### API 모델의 기본 틀

지금 있는 음악 테이블 13개에서 요청·응답 DTO, Command, Info, View를 한 번에 만들었다(2026-12-26 결정). 기능을 만들 때마다 같은 모양을 다시 정하지 않으려는 것이다. 타입만 있고, 이것을 쓰는 서비스, 저장소, 컨트롤러는 각 단계에서 만든다. 이슈 #35, PR #36으로 `dev`에 병합했다(`d20d4b3`).

| 종류 | 패키지 | 수 | 만드는 방법 |
| --- | --- | --- | --- |
| 요청 DTO | `presentation.dto` | 15 | 요청 본문. `toCommand(...)`로 Command를 만든다. 경로의 식별자와 요청한 창작자는 인자로 받는다 |
| Command | `application.command` | 17 | 유스케이스의 입력 |
| Info | `application.info` | 12 | 쓰기의 결과. 테이블마다 하나씩이고 `from(엔터티)`로 만든다 |
| View | `application.view` | 7 | 조회의 결과. `from(엔터티)`로 만든다 |
| 응답 DTO | `presentation.dto` | 10 | `from(Info)`, `from(View)`로 만든다 |

| 묶음 | 요청 DTO | Command | Info | View | 응답 DTO |
| --- | --- | --- | --- | --- | --- |
| 장르 | `RegisterGenreRequest`, `UpdateGenreRequest` | `RegisterGenreCommand`, `UpdateGenreCommand` | `MusicGenreInfo` | `MusicGenreView` | `GenreResponse`, `GenreAdminResponse` |
| 아티스트 | `CreateArtistRequest`, `UpdateArtistRequest` | `CreateArtistCommand`, `UpdateArtistCommand` | `MusicArtistInfo` | `MusicArtistView` | `ArtistResponse` |
| 트랙 | `CreateTrackRequest`, `UpdateTrackRequest`, `TrackCreditRequest`, `AddTrackPriceRequest` | `CreateTrackCommand`, `UpdateTrackCommand`, `TrackCreditCommand`, `AddTrackPriceCommand` | `MusicTrackInfo`, `MusicTrackCreditInfo`, `MusicTrackPriceInfo` | `MusicTrackView`, `MusicTrackCreditView` | `TrackResponse`, `TrackCreditResponse`, `TrackPriceResponse` |
| 릴리스 | `CreateReleaseRequest`, `UpdateReleaseRequest`, `ReplaceTracklistRequest`, `TracklistEntryRequest`, `PublishReleaseRequest` | `CreateReleaseCommand`, `UpdateReleaseCommand`, `ReplaceTracklistCommand`, `TracklistEntryCommand`, `PublishReleaseCommand` | `MusicReleaseInfo`, `MusicReleaseTrackInfo` | `MusicReleaseView`, `MusicReleaseTrackView` | `ReleaseResponse`, `ReleaseTrackResponse` |
| 음원 버전 | `CreateAudioVersionRequest`, `RightsDeclarationRequest` | `CreateAudioVersionCommand`, `DeclareRightsCommand`, `RightsDeclarationCommand` | `MusicAudioVersionInfo`, `MusicAudioRenditionInfo`, `MusicRightsDeclarationInfo` | `MusicAudioVersionView` | `AudioVersionResponse`, `RightsDeclarationResponse` |
| 재생 | 없음 | `IssuePlaybackCommand` | `MusicPlaybackEligibilityInfo`, `MusicPlaybackGrantInfo` | 없음 | 없음 |

만든 규칙:

- 모두 record다. 값 객체는 풀어서 담는다(장르 코드와 ISRC는 문자열, 금액은 `BigDecimal`과 통화). domain의 enum은 그대로 쓴다.
- 요청의 검증은 필수 여부와 컬럼 길이만 본다. 장르 개수, 가격 하한, 미리듣기 길이 같은 업무 규칙은 domain이 검사한다.
- 수정 요청과 수정용 Command에서 null은 "바꾸지 않는다"는 뜻이다.
- Command에는 요청한 창작자의 식별자가 들어간다(`ownerCreatorId`, `requesterCreatorId`). 소유자 확인은 application이 한다.
- 선택 항목인 임베디드 값(장르, ISRC, 커버, 원본, 형식, 음량)은 없으면 null로 옮긴다.
- 응답 DTO의 필드 설명은 `HealthController`의 모양대로 `@Schema`에 적는다.

만들지 않은 것:

- 재생 허가의 응답과 View. `manifestUrl`과 `gainDb`는 테이블에 없는 값이라 재생 기능에서 만든다.
- 보관함, 검색처럼 여러 테이블을 엮는 조회의 View.
- 이벤트로 들어오는 재생 자격 반영의 Command. 이벤트 계약이 정해지지 않았다.
- 이미지와 음원의 업로드 URL 응답, 관리자의 테이크다운과 중복 검토 요청.
- 음원 버전 Info의 음향 지문. 크고 내부에서만 쓴다.

검증:

- `dev`(`9ced651`)의 엔터티와 프로젝트의 jar로 컴파일했다. Lombok은 내려받을 수 없어 게터를 손으로 편 엔터티 사본을 썼다.
- 엔터티를 채워 `from()`의 결과를 필드 경로와 대조했고(Info·View 19개), 변환 메서드 32개를 이름으로 대조했다. 모두 맞았다.
- 요청 record에 Hibernate Validator 9.1.6을 돌려 20가지 입력에서 위반이 기대한 경로에 나오는 것을 봤다.
- 실제 Lombok과 JUnit으로 돌리는 `./gradlew build`는 PR #36의 CI에서 통과했다(`3c8744e`).

### 단계 3. 아티스트 등록·조회

기능은 F-M01(아티스트 관리)과 F-M08(탐색)이다. 창작자 한 명이 여러 활동명(아티스트)을 가질 수 있고, 수익은 소유 창작자에게 간다. 음악의 첫 쓰기 API다.

세 조각으로 나눠 계획했다(2026-12-26). 구현은 세 조각을 함께 했고 이슈 하나, 브랜치 하나, PR 하나로 올린다(2026-12-27). 커밋은 목적별로 나눴다. 루트 `common`의 오류 코드, content 공통의 틀, 아티스트 API, 문서다.

| 조각 | API | 로그인 | 직접 쓸 것 | 맡길 것 | 먼저 필요한 것 |
| --- | --- | --- | --- | --- | --- |
| 3-1 조회 | `GET /music/artists/{artistId}` | 필요 없다 | 없음(오류 코드의 이름은 정했다) | `MusicErrorCode`의 틀, `MusicArtistRepository`와 어댑터, 조회 서비스, 컨트롤러, 테스트 | 없음 |
| 3-2 등록 | `POST /music/artists` | 창작자(임시 헤더) | `MusicArtist.create`, `changeGenres`와 단위 테스트 | 등록 서비스, 컨트롤러, 테스트. 활동명 중복과 활성 장르의 확인. 헤더가 없을 때 401로 바꾸는 처리, `common`의 `LOGIN_REQUIRED`, 창작자 확인 포트와 임시 어댑터 | 없음. 임시 방식으로 만든다 |
| 3-3 수정 | `PATCH /music/artists/{artistId}` | 소유 창작자(임시 헤더) | `rename`, `updateProfile`과 단위 테스트 | 수정 서비스, 컨트롤러, 테스트. 소유자 확인 | 3-2 |

요청과 응답의 타입은 API 모델에 이미 있다. `CreateArtistRequest`, `UpdateArtistRequest`, `CreateArtistCommand`, `UpdateArtistCommand`, `MusicArtistInfo`, `MusicArtistView`, `ArtistResponse`다. 조회는 View를, 등록과 수정은 Info를 돌려준다.

계획에서 3-1을 먼저 둔 이유: 로그인 헤더가 정해지지 않아도 만들 수 있다. 그리고 오류 코드, 없는 대상의 404, 식별자로 하나를 읽는 저장소 메서드처럼 뒤의 조각이 쓰는 틀이 여기서 생긴다.

규칙. domain에 두는 것과 application에 두는 것을 나눈다(이슈 #23 본문).

| 규칙 | 두는 곳 | 어긋나면 |
| --- | --- | --- |
| 활동명은 보이는 글자가 하나 이상 있고 100자 이하다 | 요청 검증과 domain(`create`, `rename`) | 요청 검증에서 `VALIDATION_FAILED`. 요청 검증을 지난 값을 domain이 거절하면 `ARTIST_NAME_INVALID` |
| 장르는 최대 3개이고 중복이 없다 | domain(`changeGenres`) | 장르 개수 오류 |
| 소유 창작자는 바뀌지 않는다 | domain. 바꾸는 메서드를 두지 않는다 | 해당 없음 |
| 새로 고르는 장르는 활성 코드여야 한다(BR-M22) | application. 장르 저장소를 읽는다 | 고를 수 없는 장르 |
| 같은 창작자 안에서 활동명이 겹치지 않는다 | application. DB의 `uq_music_artist_owner_name`이 마지막으로 막는다 | 활동명 중복 |
| 수정은 소유 창작자만 한다 | application | 소유자가 아님 |
| 수정에서 보내지 않은 항목은 바꾸지 않는다 | application. Command의 null은 "바꾸지 않음"이다 | 해당 없음 |
| 수정에서 장르를 보내면 전체를 바꾼다. 빈 목록이면 모두 지운다 | domain(`changeGenres`) | 해당 없음 |
| 이미 붙어 있는 장르는 그 뒤에 꺼졌더라도 그대로 둘 수 있다(BR-M22). 새로 넣는 코드만 활성인지 본다 | application | 고를 수 없는 장르 |
| 응답의 장르는 코드 순서다. 테이블에 순서가 없어서 등록 응답과 조회 응답이 달라지지 않게 맞춘다 | application(Info, View) | 해당 없음 |

- 프로필 이미지는 이 단계에서 받지 않는다. 업로드 방식이 정해진 뒤에 한다. `updateProfile`은 소개만 바꾼다.
- `IllegalArgumentException`을 던지는 값 객체를 `BusinessException`으로 바꾸는 것(이슈 #23 본문)은 이 단계에서 `MusicGenreCode`만 했다(2026-12-27). `Money`, `Isrc`는 단계 4에서 바꿨다(`TRACK_PRICE_INVALID`, `ISRC_INVALID`, 2026-12-28).
- 형식이 틀린 장르 코드를 요청으로 보내면 요청 검증에서 400 `VALIDATION_FAILED`로 나간다(2026-12-27에 바꿨다. 그 전에는 `GENRE_NOT_SELECTABLE`이었다). `GENRE_CODE_INVALID`는 그 확인을 거치지 않고 장르 코드를 만드는 코드가 생겼을 때의 마지막 방어다.

불변식(2026-12-27). 위의 규칙 가운데 아티스트가 어떤 경로로 바뀌든 지켜져야 하는 것이다. 지키는 곳을 겹으로 두고, 불변식마다 위반 입력을 거부하는 테스트를 붙였다. 지키는 곳은 바깥부터 요청 검증, application, domain, DB다. domain은 요청 검증이 걸러 줬다고 믿지 않고 스스로 거절한다.

| 불변식 | 지키는 곳 | 어긋나면 | 위반을 거부하는지 보는 테스트 |
| --- | --- | --- | --- |
| 식별자는 만들 때 UUID v7로 채운다 | domain(`create`) | 해당 없음 | `MusicArtistTest` 2개 |
| 소유 창작자가 있다 | domain(`create`), DB의 NOT NULL | `IllegalArgumentException`. 헤더가 없으면 401이 먼저라 요청으로는 생기지 않는다 | `MusicArtistTest` 1개, `MusicArtistApiTest` 2개(헤더 없음) |
| 소유 창작자는 바뀌지 않는다 | domain(바꾸는 메서드가 없다), 컬럼의 `updatable = false` | 해당 없음 | `MusicArtistTest` 1개(공개 메서드의 이름을 본다), `MusicArtistApiTest` 1개(코드가 값을 바꿔도 DB의 값은 그대로다) |
| 활동명은 보이는 글자가 하나 이상 있고 100자 이하다 | 요청 검증(보이는 글자와 길이), domain(`create`, `rename`), DB의 NOT NULL과 `varchar(100)` | 요청 검증은 `VALIDATION_FAILED`, domain은 `ARTIST_NAME_INVALID` | `MusicArtistTest` 5개(33번 실행), `MusicArtistApiTest` 7개와 DB에 직접 넣어 보는 2개 |
| 장르는 최대 3개다 | 요청 검증, domain(`changeGenres`) | 요청 검증은 `VALIDATION_FAILED`, domain은 `ARTIST_GENRE_LIMIT_EXCEEDED` | `MusicArtistTest` 2개, `MusicArtistApiTest` 2개 |
| 같은 장르가 두 번 들어가지 않는다 | domain(`changeGenres`), DB의 `uq_music_artist_genre_artist_genre` | `ARTIST_GENRE_LIMIT_EXCEEDED` | `MusicArtistTest` 2개, `MusicArtistApiTest` 1개와 DB에 직접 넣어 보는 1개 |
| 장르는 `changeGenres`로만 바뀐다 | domain. `getGenres()`는 읽기 전용이고, 넘겨받은 목록은 복사해서 쓴다 | `UnsupportedOperationException` | `MusicArtistTest` 2개 |
| 거절된 변경은 아무것도 남기지 않는다 | domain(검사한 뒤에 바꾼다), application(저장소를 읽는 확인을 끝낸 뒤에 바꾼다), 트랜잭션 | 해당 없음 | `MusicArtistTest` 3개, `MusicArtistCommandServiceTest` 3개, `MusicArtistApiTest` 3개 |
| 장르 코드는 형식에 맞다. 소문자로 시작하고 소문자, 숫자, 밑줄만 쓰며 2~40자다 | `MusicGenreCode` | `GENRE_CODE_INVALID` | `MusicGenreCodeTest` 4개(21번 실행) |
| 소개는 1,000자 이하다(2026-12-27 추가) | 요청 검증, domain(`create`, `updateProfile`) | 요청 검증은 `VALIDATION_FAILED`, domain은 `IllegalArgumentException` | `MusicArtistTest` 1개, `MusicArtistApiTest` 1개 |
| 활동명과 소개에 줄바꿈과 탭이 아닌 제어 문자가 없다(2026-12-27에는 NUL 문자만 막았고, 2026-12-28에 넓혔다) | 요청 검증, domain(`create`, `rename`, `updateProfile`) | 요청 검증은 `VALIDATION_FAILED`, domain은 활동명이 `ARTIST_NAME_INVALID`, 소개가 `IllegalArgumentException` | `MusicArtistTest` 2개, `MusicArtistApiTest` 2개 |
| 붙이는 장르는 등록된 장르이고, 새로 고르는 장르는 활성이다(BR-M22) | application, DB의 `fk_music_artist_genre_genre_code` | `GENRE_NOT_SELECTABLE` | `MusicArtistCommandServiceTest` 3개, `MusicArtistApiTest` 2개와 저장소로 직접 넣어 보는 1개 |
| 같은 창작자 안에서 활동명이 겹치지 않는다 | application, DB의 `uq_music_artist_owner_name` | `ARTIST_NAME_DUPLICATED` | `MusicArtistCommandServiceTest` 2개, `MusicArtistApiTest` 3개 |
| 등록은 창작자만, 수정은 소유 창작자만 한다 | application | `CREATOR_REQUIRED`, `ARTIST_NOT_OWNED` | `MusicArtistCommandServiceTest` 2개, `MusicArtistApiTest` 2개 |

어긴 것을 알리는 방법은 둘로 나눴다.

- 요청으로 어길 수 있는 규칙(활동명, 장르 개수, 장르 코드의 형식)은 `BusinessException`과 오류 코드로 알린다. 400이 나간다.
- 부르는 코드의 잘못(소유 창작자가 null, 장르 목록이 null)은 `IllegalArgumentException`이다. 요청으로는 생기지 않고, 생기면 공통 처리가 500 `INTERNAL_ERROR`로 답한다.

불변식을 붙이면서 바꾼 것:

| 곳 | 바꾼 것 | 이유 |
| --- | --- | --- |
| `MusicArtist.rename` | 보이는 글자가 하나도 없는 활동명을 받지 않는다(2026-12-27 결정) | 줄바꿈 없는 공백(U+00A0), 폭 없는 공백(U+200B), 한글 채움 문자(U+3164)만 보내도 등록되던 것을 막았다. 기준은 아래 "보이는 글자"에 있다 |
| `MusicArtist.rename` | 활동명 위반을 `IllegalArgumentException`에서 `ARTIST_NAME_INVALID`로 | 수정 API에 전각 공백(U+3000)뿐인 활동명을 보내면 요청 검증을 지나 여기서 거절되는데, 바꾸기 전에는 500이 나갔다(테스트로 확인했다). 지금은 400이다 |
| `MusicArtist.changeGenres` | 목록이 null이거나 null이 들어 있으면 `IllegalArgumentException` | 전에는 `NullPointerException`이었다 |
| `MusicArtist.getGenres` | 읽기 전용으로 내준다 | `@Getter`가 내준 목록에 넣고 빼면 개수와 중복 규칙을 지나칠 수 있었다 |
| `MusicArtistCommandService.update` | 저장소를 읽는 확인(활동명 중복, 활성 장르)을 모두 끝낸 뒤에 바꾼다 | 거절할 요청이면 아티스트를 건드리기 전에 끝난다. 아티스트가 거절하는 경우는 예외로 트랜잭션이 되돌려진다 |
| `UpdateArtistRequest` | 활동명 패턴에 `(?s)`를 더했다 | 줄바꿈이 든 활동명을 등록은 받고 수정은 "공백일 수 없습니다"로 거절했다. 검증하다 찾았다 |
| `MusicGenreCode` | 형식 위반을 `IllegalArgumentException`에서 `GENRE_CODE_INVALID`로 | 이슈 #23의 할 일이다. 직접 쓴 파일의 한 줄이라 커밋을 따로 두었다 |
| OpenAPI 문서 | 수정의 400에 `ARTIST_NAME_INVALID`의 설명과 예시 본문 | 새 `code`를 부르는 쪽이 알 수 있게 |

보이는 글자. 활동명에는 화면에 보이는 글자가 하나는 있어야 한다.

- 보이는 글자로 치는 것: 유니코드 분류가 문자(L), 숫자(N), 문장부호(P), 기호(S)인 글자. 한글, 자모, 영문, 한자, 가나, 숫자, `!` 같은 문장부호, `+` 같은 기호, 이모지가 여기에 든다.
- 보이지 않는 것으로 치는 것: 공백류(스페이스, 탭, 줄바꿈, 전각 공백 U+3000, 줄바꿈 없는 공백 U+00A0), 제어 문자, 서식 문자(폭 없는 공백 U+200B, 폭 없는 이음 문자 U+200D, BOM U+FEFF, 소프트 하이픈 U+00AD), 결합 문자(변형 선택자 U+FE0F 등), 사용자 정의 영역, 아직 배정되지 않은 코드.
- 문자나 기호로 분류되지만 빈칸으로 보여서 따로 뺀 다섯 개: 한글 채움 문자 U+115F, U+1160, U+3164, U+FFA0과 점자 빈칸 U+2800. 한글 채움 문자는 유니코드가 화면에 그리지 않게 정한 글자(Default_Ignorable_Code_Point)다.
- 보이는 글자가 하나라도 있으면 받고, 받은 이름을 그대로 저장한다. 앞뒤 공백이나 섞여 있는 보이지 않는 글자를 지우지 않는다("정할 것"의 직접 23번).
- 한계: 분류는 JDK가 아는 유니코드 판을 따른다. JDK 21은 유니코드 15.0이라, 그 뒤에 나온 이모지 하나만으로 된 이름은 거절된다.
- 요청 검증(`@HasVisibleText`)도 같은 기준을 쓴다. PR #44에서는 요청 검증이 공백만 봤고 나머지는 아티스트가 `ARTIST_NAME_INVALID`로 거절했다. 아래 "요청 검증 강화"에서 바꿨다.

PR #44에는 같은 입력에 등록과 수정의 `code`가 다른 곳이 하나 있었다. 전각 공백뿐인 활동명이 등록에서 `VALIDATION_FAILED`, 수정에서 `ARTIST_NAME_INVALID`였다. "요청 검증 강화"에서 둘 다 `VALIDATION_FAILED`로 맞췄다.

테스트가 불변식을 실제로 지키는지는 규칙을 하나씩 일부러 깨서 확인했다. 31가지를 깼고 31가지 모두 테스트가 실패했다.

- domain과 서비스 26가지: 소유 창작자·활동명·장르 목록의 null 검사, 보이는 글자 검사(빼기, `isBlank()`로 되돌리기, 한글 채움 문자를 보이는 글자로 치기, 기호나 문장부호를 빼기, 결합 문자·서식 문자·공백류·사용자 정의 영역을 보이는 글자로 치기), 길이 100과 101, 장르 개수 2와 4, 중복 검사, 지운 뒤에 검사하기, 교체하지 않고 더하기, 목록을 그대로 내주기, 소유 창작자를 바꾸는 메서드 두기, 장르 코드에 대문자 허용, 오류 코드를 `IllegalArgumentException`으로 되돌리기, 서비스가 확인 전에 바꾸기.
- 저장까지 가는 5가지: `updatable = false` 빼기, 수정 요청의 패턴에서 `(?s)` 빼기, 유일 조건 위반을 오류 코드로 바꾸는 처리 빼기, 활동명 위반을 `IllegalArgumentException`으로 되돌리기(API가 500을 낸다), 보이는 글자 검사를 `isBlank()`로 되돌리기.

불변식으로 막지 않은 것: 활동명의 앞뒤 공백과 줄바꿈, 보이는 글자 사이에 섞인 보이지 않는 글자("정할 것"의 직접 23번), 장르만 바꿨을 때의 `updated_at`(직접 22번).

요청 검증 강화(2026-12-27, PR #44 병합 뒤). 형식이 틀린 요청은 DTO의 어노테이션이 모두 막고 `code`는 `VALIDATION_FAILED` 하나로 모은다. 어떤 항목인지는 `errors`에 있다. domain의 검사는 그대로 둔다. DTO를 거치지 않는 코드에서도 규칙이 지켜져야 하기 때문이다. 위에 적은 테스트의 개수와 규칙을 깨 본 결과는 PR #44 때의 것이다.

| 항목 | 요청 검증 | 바뀐 것 |
| --- | --- | --- |
| 활동명 | 등록은 `@NotNull`. 함께 `@HasVisibleText`, 100자, `@StorableText` | 보이는 글자가 없으면 `ARTIST_NAME_INVALID`이던 것이 `VALIDATION_FAILED`가 된다. 등록과 수정이 같다 |
| 소개 | 1,000자, `@StorableText` | 길이에 끝이 없던 것을 막는다. domain도 같은 길이를 지킨다 |
| 장르 | 3개, 값마다 `@NotNull`과 코드의 형식(`MusicGenreCode.FORMAT`) | 4개 이상과 틀린 형식을 DB를 읽기 전에 거절한다. 같은 장르가 두 번이면 `ARTIST_GENRE_LIMIT_EXCEEDED`, 없거나 꺼 둔 장르면 `GENRE_NOT_SELECTABLE` 그대로다 |

`@StorableText`는 줄바꿈과 탭이 아닌 제어 문자가 든 문자열을 거절한다. 처음에는 NUL 문자만 막았고 단계 4에서 넓혔다(2026-12-28). `@HasVisibleText`는 domain의 `VisibleCharacters`로 판단해 `MusicArtist`와 기준이 같다.

오류 코드. 이름은 아래대로 쓰고 `MUSIC_` 같은 접두사는 붙이지 않는다(2026-12-26 결정). 응답의 `code`로 나가므로 한 번 내보낸 이름은 바꾸지 않는다. `MusicErrorCode`는 `CommonErrorCode`와 같은 모양으로 만든다.

| 코드 | 두는 곳 | 종류 | 상태 코드 | 언제 | 조각 |
| --- | --- | --- | --- | --- | --- |
| `ARTIST_NOT_FOUND` | `MusicErrorCode` | `NOT_FOUND` | 404 | 그 식별자의 아티스트가 없다 | 3-1 |
| `ARTIST_NAME_DUPLICATED` | `MusicErrorCode` | `CONFLICT` | 409 | 같은 창작자에게 같은 활동명이 이미 있다 | 3-2, 3-3 |
| `ARTIST_NAME_INVALID` | `MusicErrorCode` | `INVALID` | 400 | 활동명이 규칙에 어긋난다. domain의 마지막 방어이고 지금의 API로는 나가지 않는다. 요청 검증이 먼저다(2026-12-27 추가) | 3-2, 3-3 |
| `ARTIST_GENRE_LIMIT_EXCEEDED` | `MusicErrorCode` | `INVALID` | 400 | 같은 장르가 두 번 들어 있다. 3개를 넘는 것은 요청 검증이 먼저 막는다 | 3-2, 3-3 |
| `GENRE_NOT_SELECTABLE` | `MusicErrorCode` | `INVALID` | 400 | 없는 장르 코드이거나 꺼 둔 장르다 | 3-2, 3-3 |
| `GENRE_CODE_INVALID` | `MusicErrorCode` | `INVALID` | 400 | 장르 코드의 형식이 틀렸다. 지금의 API로는 나가지 않는다. 요청 검증이 먼저다(2026-12-27 추가) | 해당 없음 |
| `ARTIST_NOT_OWNED` | `MusicErrorCode` | `FORBIDDEN` | 403 | 요청한 창작자가 소유자가 아니다 | 3-3 |
| `CREATOR_REQUIRED` | `ContentErrorCode`(content 공통) | `FORBIDDEN` | 403 | 요청자가 창작자가 아니다 | 3-2 |
| `LOGIN_REQUIRED` | `CommonErrorCode`(`common`) | `UNAUTHENTICATED` | 401 | 요청한 사람을 알리는 헤더가 없다 | 3-2, 3-3 |

오류 코드를 두는 곳은 그 뜻을 함께 쓰는 범위로 정했다(2026-12-27, 추천안대로 구현).

| 함께 쓰는 범위 | 두는 곳 |
| --- | --- |
| 모든 서비스 | 루트 `common` 모듈의 `CommonErrorCode`. 바꾸면 모든 서비스가 영향을 받으므로 어디서나 같은 뜻인 것만 둔다 |
| content-service 안의 음악과 소설 | `content.common.application.ContentErrorCode` |
| 음악만 | `content.music.domain.MusicErrorCode` |

- `CREATOR_REQUIRED`는 2026-12-26에 `MusicErrorCode`에 둔다고 적었다가 `ContentErrorCode`로 옮겼다. 소설에도 창작자 API가 있어서 음악 패키지에 두면 소설이 음악을 가져다 쓰게 된다.
- 헤더가 없는 요청은 400이 아니라 401로 답하고 코드는 `LOGIN_REQUIRED`다(2026-12-26 결정). 음악만의 오류가 아니어서 `common`에 두었다.
- 헤더의 값이 UUID가 아니면 400 그대로다.

요청한 창작자를 받는 방법. 임시 방식으로 먼저 만들고, 정해지면 거기에 맞춘다(2026-12-26 결정).

로그인이 붙으면 게이트웨이가 로그인을 확인하고, 누가 요청했는지를 요청 헤더에 적어 서비스로 넘기게 된다. 서비스는 로그인 정보가 어디에 있는지 모르고 그 헤더만 읽는다. 지금은 그 헤더의 이름도, 값이 회원 식별자인지 창작자 식별자인지도 정해지지 않았고, 게이트웨이의 로그인 확인도 없다("팀과 정할 것"). `dev`의 gateway-server에는 필터가 없고 user-service는 골격만 있다.

로그인 세션은 Redis에 두지 않는다(팀 회의 결정, 2026-12-26에 반영). 2026-12-25의 "Redis 세션으로 확인한다"(POL-25)를 대신한다. 음악에서 달라지는 코드는 없다. content-service는 헤더만 읽으므로 세션을 어디에 두든 같다. 지킬 것은 하나다. content-service는 로그인을 확인하려고 Redis나 세션 저장소에 붙지 않는다. 지금 content-service에는 Redis 의존성과 설정이 없다.

- 임시 헤더의 이름은 `creatorId`다(2026-12-26 결정). 값은 요청한 창작자의 식별자(UUID)다. 게이트웨이가 채워 주지 않으므로 부르는 쪽(Swagger, curl, 화면)이 값을 직접 넣는다.
- 쓰기 API의 컨트롤러 메서드가 `@RequestHeader UUID creatorId`로 받아 `toCommand(creatorId)`에 넘긴다. 헤더 이름을 따로 적지 않으면 Spring이 매개변수 이름을 헤더 이름으로 쓴다. application과 domain은 헤더를 모른다.
- 헤더가 없을 때 401로 바꾸는 처리는 `content.common.presentation.RequesterHeaderExceptionHandler`가 한다. `creatorId` 헤더가 없을 때만 401로 바꾸고, 다른 헤더가 없을 때는 공통 처리에 넘겨 400이 나간다.
- 창작자 확인: 등록할 때 요청자가 창작자인지 묻는 포트가 `content.common.application.CreatorVerifier`다. user-service에 그 API가 없으므로 구현은 임시 어댑터 `content.common.infrastructure.TemporaryCreatorVerifier`이고 모든 요청자를 창작자로 본다. 거절되는 경우는 테스트에서 포트를 목으로 바꿔 본다. 수정은 소유자인지만 본다.
- 임시인 동안의 한계: 헤더의 값을 확인하는 곳이 없어서 누구나 아무 창작자의 이름으로 요청할 수 있다. 개발 단계에서만 쓴다. 로그인이 붙으면 게이트웨이가 밖에서 들어온 이 헤더를 지우고 자기가 채워야 한다.

헤더가 어떻게 묶이는지 확인한 것(2026-12-26, Spring Boot 4.2.0과 `common`의 오류 처리로 띄운 시험 서버. 저장소의 코드는 아니다):

| 보낸 것 | 결과 |
| --- | --- |
| `creatorId: <UUID>` | 받는다 |
| `CreatorId`, `creatorid`처럼 대소문자만 다른 이름 | 받는다. 헤더 이름은 대소문자를 가리지 않는다 |
| `X-Creator-Id`, `creator-id` | 받지 않는다. 헤더가 없는 것과 같다 |
| 헤더가 없거나 값이 비었다 | 기본은 400 `BAD_REQUEST`다. 처리를 하나 더하면 401 `LOGIN_REQUIRED`가 되고, 다른 헤더가 없을 때는 400 그대로다 |
| 값이 UUID가 아니다 | 400 `BAD_REQUEST` |

매개변수 이름이 헤더 이름이 되려면 `-parameters`로 컴파일해야 한다. Spring Boot의 Gradle 플러그인이 이 옵션을 켠다.

나중에 바꿀 것:

| 정해지는 것 | 바꾸는 곳 |
| --- | --- |
| 헤더의 이름 | 쓰기 API 컨트롤러의 `@RequestHeader`와, 헤더가 없을 때 401로 바꾸는 곳 |
| 헤더의 값이 회원 식별자로 정해지면 | 창작자 확인 포트에 "회원 식별자로 창작자 찾기"를 더한다. 부르는 자리는 그때 정한다 |
| user-service의 창작자 확인 API | 임시 어댑터를 WebClient 어댑터로 바꾼다. 포트와 서비스는 그대로다 |
| 게이트웨이의 로그인 확인 | 게이트웨이의 필터. 밖에서 온 헤더를 지우고 게이트웨이가 채운다 |

넣은 것(2026-12-27):

| 곳 | 넣은 것 |
| --- | --- |
| 루트 `common` | `CommonErrorCode.LOGIN_REQUIRED` |
| `content.common` | `ContentErrorCode`, `CreatorVerifier`와 임시 어댑터, `RequesterHeader`, `RequesterHeaderExceptionHandler`, OpenAPI 문서용 `ProblemResponse` |
| `music.domain` | `MusicErrorCode`, `MusicArtistRepository`, `MusicArtist`의 `create`·`rename`·`updateProfile`·`changeGenres`와 읽기 전용 `getGenres`, `MusicGenreRepository.findActiveByCodes`, `MusicGenreCode`의 오류 코드 |
| `music.infrastructure` | `MusicArtistJpaRepository`, `MusicArtistRepositoryAdapter`. 유일 조건 위반을 `ARTIST_NAME_DUPLICATED`로 바꾼다 |
| `music.application` | `MusicArtistQueryService`, `MusicArtistCommandService`(등록, 수정) |
| `music.presentation` | `MusicArtistController`, `ArtistApiDocs`, 요청·응답 DTO의 설명과 예시 |

Command, Info, View, 요청·응답 DTO는 API 모델(PR #36)의 것을 그대로 썼다. 게이트웨이 라우트(`/music/**`)도 있던 것이다.

OpenAPI 문서. 다른 서비스 담당자가 보고 요청할 수 있게 적었다.

- 묶음은 "음악 아티스트", 작업 이름은 `getArtist`, `createArtist`, `updateArtist`다.
- 누가 부르는지, 요청한 사람을 어떻게 알리는지, 규칙, 오류는 `code`로 분기한다는 것을 설명에 적었다.
- `creatorId`는 헤더 입력란으로 나온다. 필수, UUID, 예시 값, 임시 헤더라는 설명이 붙는다.
- 요청과 응답의 필드마다 설명과 예시가 있다.
- 상태 코드마다 언제 나는지와 `code`를 적었고, 오류 본문의 모양(`ProblemResponse`)과 `code`별 예시 본문 17개가 있다.

테스트. 창작자는 목 데이터다. user-service가 없으므로 고정한 식별자를 쓰고, 창작자 확인 포트를 목으로 바꿔 답하게 한다.

| 테스트 | 보는 것 | 목 데이터 | 수 |
| --- | --- | --- | --- |
| `MusicArtistTest` | domain의 불변식. 만들기, 소유 창작자, 이름, 소개, 장르 | 고정한 창작자 식별자와 장르 코드 | 21개(61번 실행) |
| `MusicGenreCodeTest` | 장르 코드의 형식 | 없음 | 4개(21번 실행) |
| `MusicAggregateBoundaryTest` | 음악 domain 전체의 애그리거트 경계. 클래스의 모양을 리플렉션으로 본다 | 없음 | 9개 |
| `MusicArtistCommandServiceTest` | 등록과 수정의 확인 순서와 규칙. DB와 Docker가 필요 없다 | 저장소 둘과 창작자 확인 포트를 Mockito로 바꾼다 | 14개 |
| `MusicArtistApiTest` | 컨트롤러에서 DB까지, 그리고 DB의 제약. PostgreSQL 17 컨테이너 | 창작자, 다른 창작자, 창작자가 아닌 사람. 창작자 확인 포트를 `@MockitoBean`으로 바꾼다 | 35개 |

확인한 것(2026-12-27). 저장소 밖에서 했다. `dev`의 소스에 이 변경을 얹어 실제 jar로 컴파일하고 실행했다(Spring Boot 4.2.0, Lombok, Flyway 12.11.0, springdoc 3.3.0, JUnit 6.1.3, Mockito).

- 컴파일: `common`과 content-service의 본 코드와 테스트 전체. `-Xlint:all`에서 경고가 없다.
- 단위 테스트 58개 통과. 기존 31개와 새 27번 실행이다.
- `MusicArtistApiTest` 24개와 `MusicGenreApiTest` 5개 통과. Docker가 없어서 컨테이너 대신 PostgreSQL 16에 붙여 돌렸다. 테스트 소스는 그대로이고 Testcontainers의 타입 넷만 이름이 같은 대역으로 바꿨다.
- 서버를 띄워 보낸 요청 확인 63개 통과. Flyway가 마이그레이션 세 개를 적용한 PostgreSQL 16이다. 같은 활동명의 등록을 동시에 30건 보내면 201이 하나, 409가 29건이고, 같은 이름으로의 수정을 동시에 20건 보내면 200이 하나, 409가 19건이다. 500은 없었다.
- `common`의 테스트 17개 통과(`CommonErrorCode`를 바꿨다).
- OpenAPI: springdoc이 만든 `/v3/api-docs`에서 위 내용을 확인했고 `/swagger-ui.html`이 열린다.

불변식을 붙인 뒤에 확인한 것(2026-12-27). 같은 방법으로 저장소 밖에서 했다. 위의 수는 불변식을 붙이기 전의 것이다.

- 컴파일: 본 코드와 테스트 전체. `-Xlint:all`에서 경고가 없다.
- 단위 테스트 93개 통과. `MusicArtistTest` 27번, `MusicGenreCodeTest` 21번, `MusicArtistCommandServiceTest` 14개, 기존 31개다.
- `MusicArtistApiTest` 33개와 `MusicGenreApiTest` 5개 통과. PostgreSQL 16에 붙였다.
- 서버를 띄워 보낸 요청 확인 91개 통과. 불변식을 깨려는 요청 28개를 더했다. 거절된 수정 뒤에 조회와 DB가 그대로인지, 끝난 뒤 DB 전체에 장르가 4개 이상인 아티스트나 공백뿐인 활동명, 겹치는 활동명이 없는지를 본다. 서버 로그에 ERROR가 없다.
- 규칙을 일부러 깬 22가지를 테스트가 모두 잡았다(위의 "불변식").
- CI: PR #44의 `2220b5a`(불변식을 붙이기 전)에서 통과했다. PostgreSQL 17과 Testcontainers로 돌린 첫 결과다.

보이는 글자 규칙과 애그리거트 경계 점검을 넣은 뒤에 확인한 것(2026-12-27). 같은 방법으로 저장소 밖에서 했다. 지금의 수는 이것이다.

- 컴파일: 본 코드와 테스트 전체. `-Xlint:all`에서 경고가 없다.
- 단위 테스트 136개 통과. `MusicArtistTest` 61번, `MusicGenreCodeTest` 21번, `MusicAggregateBoundaryTest` 9개, `MusicArtistCommandServiceTest` 14개, 기존 31개다.
- `MusicArtistApiTest` 35개, `MusicGenreApiTest` 5개, `MusicSchemaMigrationTest` 5개 통과. PostgreSQL 16에 붙였다. 엔터티에 getter를 더했어도 매핑 검증(`validate`)이 그대로 통과한다.
- 서버를 띄워 보낸 요청 확인 118개 통과. 보이지 않는 글자뿐인 활동명 열 가지를 등록과 수정에 보내면 모두 400 `ARTIST_NAME_INVALID`다. 이모지, 자모, 기호 하나짜리 이름은 등록된다. 끝난 뒤 DB의 활동명 35개 모두에 보이는 글자가 있다. 서버 로그에 ERROR가 없다.
- 규칙을 일부러 깬 것: 불변식 31가지와 애그리거트 경계 20가지를 테스트가 모두 잡았다.

확인하지 못한 것:

- [ ] Docker를 켠 로컬 `./gradlew build`(직접)
- [ ] 서버를 띄워 `/swagger-ui.html`에서 세 API를 문서의 예시로 불러 본다. 8082와 8080(직접)
- [x] CI 통과. PR #44의 `2220b5a`에서 통과했다(2026-12-27)
- [x] `2220b5a` 뒤에 더한 커밋의 CI. `5863254`에서 `./gradlew build`가 통과했다(2026-12-27). 이 빌드에 불변식 테스트, 경계 테스트, PostgreSQL 17 컨테이너를 쓰는 통합 테스트가 들어 있다. 테스트별 결과는 CI 기록에서 따로 보지 않았다

초안대로 넣은 것. 검토에서 답을 받기 전에 마무리를 먼저 하기로 해서(2026-12-27) 초안의 안을 그대로 넣었다. 같은 날 그대로 가기로 정했다.

| 항목 | 넣은 것 | 다른 안 |
| --- | --- | --- |
| 오류 코드의 위치 | 위의 세 범위. `CREATOR_REQUIRED`는 content 공통 | `MusicErrorCode`에 둔다 |
| `MusicArtist`의 팩토리와 행위 메서드 | 직접 쓰기로 한 부분이다. 초안을 넣었다. 활동명과 장르 개수는 오류 코드로 던진다(활동명은 불변식을 붙이면서 바꿨다) | 직접 다시 쓴다 |
| 장르의 순서 | 응답에서 코드 순서로 정렬한다 | 순서 컬럼을 둔다(ERD와 마이그레이션 변경) |
| 401로 바꾸는 곳 | content 공통의 예외 처리 하나 | 인자를 풀어 주는 클래스(argument resolver)를 둔다 |
| 창작자 확인의 임시 구현 | 모든 요청자를 창작자로 본다 | 정해 둔 목록만 통과시킨다 |
| 이슈와 PR의 단위 | 한 이슈, 한 PR | 조각마다 따로 |
| 통합 테스트의 PostgreSQL 컨테이너 | 테스트마다 띄운다("정할 것"의 직접 18번) | 한곳으로 뺀다 |
| 값을 비우는 방법 | 비우기 없음. 장르만 빈 배열로 지운다("정할 것"의 직접 6번) | 비우는 표시를 따로 둔다 |

### 단계 4. 트랙 등록·가격

PR #61로 `dev`에 병합했다(이슈 #54, `98ffa29`, 2026-12-28). 중점 목표는 가격의 정확성이었다("중점 목표"). 설계는 2026-12-27에 정했고, 코드는 다섯 조각으로 나눠 보고와 검토를 거쳐 넣었다("진행 방식").

"결과"와 "설계와 달라진 것"은 만든 뒤에 적었다. 그 아래는 만들기 전의 설계이고, 달라진 곳만 고쳤다.

#### 결과

가격의 불변식 여덟 가지를 어디서 지키고 어느 테스트가 보는지다. 불변식의 뜻은 아래 "가격의 불변식"에 있다.

| # | 불변식 | 지키는 곳 | 위반을 거부하는지 보는 테스트 |
| --- | --- | --- | --- |
| P1 | 가격 버전은 바뀌지 않고 지워지지 않는다 | domain, JPA `@Immutable`, DB 트리거 | `MusicTrackPriceIntegrityTest`(고치기, 지우기) |
| P2 | 현재 가격은 그 트랙의 가격이다 | domain, DB 복합 외래 키 | `MusicTrackPriceIntegrityTest`(다른 트랙의 가격을 가리키기) |
| P3 | 가격 추가와 현재 가격의 이동은 함께 일어난다 | domain의 한 메서드, 트랜잭션 | `MusicTrackPersistenceTest`(거절된 요청 뒤에 먼저 정한 가격이 남는다) |
| P4 | 100원 이상 100만 원 이하, 1원 단위, KRW | 요청 검증, `Money`, DB CHECK | `MoneyTest`, `MusicTrackPriceIntegrityTest`, `MusicTrackApiTest` |
| P5 | 겹친 변경은 하나만 확정된다 | `revision`, 저장소 어댑터 | `MusicTrackPersistenceTest`(가격, 같은 크레딧, 크레딧의 순서), `MusicTrackRepositoryAdapterTest`(교착 상태) |
| P6 | 시행 시각은 앞 버전보다 뒤다 | domain | `MusicTrackTest`(시계가 뒤로 간 경우) |
| P7 | 소유 창작자만 정한다 | application | `MusicTrackCommandServiceTest`, `MusicTrackApiTest` |
| P8 | 같은 금액이면 버전이 늘지 않는다 | domain | `MusicTrackTest`, `MusicTrackPersistenceTest`, `MusicTrackApiTest` |

확인한 것:

| 확인 | 결과 |
| --- | --- |
| 컨테이너가 필요 없는 테스트 | content-service 264개가 통과했다. 컨테이너를 쓰는 클래스 6개를 빼고 돌린 `./gradlew build`다 |
| 컨테이너를 쓰는 테스트 | 94개가 통과했다. 컨테이너 대신 PostgreSQL 16에 붙여 돌렸다 |
| 겹친 요청 | 한 트랙에 가격 셋, 제목 하나, 크레딧 하나를 동시에 보내는 것을 580번 되풀이했다. 2,900건 가운데 성공한 608건과 `revision`(608)이 같았고 나머지 2,292건은 모두 `TRACK_EDIT_CONFLICT`였다. 매번 현재 가격의 버전과 금액이 짝이 맞았다. 이 되풀이 시험은 저장소에 넣지 않았고, 같은 경우를 정해진 순서로 만드는 테스트를 넣었다 |
| 규칙을 일부러 깨 보기 | domain의 규칙 17가지, 연주곡·저장소·서비스의 규칙 15가지와 DB 오류를 바꾸는 코드 2가지, 제어 문자 5가지를 하나씩 깼고 테스트가 모두 잡았다. 검증 어노테이션 37개 가운데 하나를 빼는 것은 잡지 못해 테스트를 더했다 |
| 이상한 금액 | `1e10000000`, 9가 900개인 수, 소수 28자리, `true`, 배열을 API로 보냈다. 모두 400이고 500은 없었다 |

확인하지 못한 것:

- 위의 결과는 PostgreSQL 16의 것이다. PostgreSQL 17 컨테이너를 쓰는 전체 `./gradlew build`의 결과(CI)는 옮겨 적지 않았다.
- 게이트웨이(8080)를 거친 호출과 Swagger 화면은 확인했다는 기록이 아직 없다. `/music/**` 라우트는 이미 있다.
- 공개된 트랙을 누구나 보는 길은 HTTP로 시험하지 못했다. 공개하는 기능이 발매 단계에 생긴다.

나중에 바꿀 것:

- `creatorId` 헤더와 창작자 확인은 임시다. 바꿀 곳은 "단계 3"의 "나중에 바꿀 것"과 같다.
- 가격 정책 버전은 `PricePolicyProvider` 포트의 임시 구현(`TemporaryPricePolicyProvider`)이 고정값을 준다. policy-service의 API가 생기면 어댑터를 바꾼다. 그때까지 쌓인 가격 버전에는 임시 값이 남으므로 출시 전에 개발 데이터를 비운다.
- 가격 상한을 바꾸려면 두 곳을 바꾼다. `Money`의 상수와 DB의 CHECK다. CHECK는 새 마이그레이션 파일로 바꾼다.

#### 설계와 달라진 것

| 설계 | 만든 것 | 이유 |
| --- | --- | --- |
| 가사와 언어는 선택 항목이다 | 연주곡 표시(`isInst`)를 더했다. 요청과 응답에서는 `inst`다. 연주곡에 가사나 가사 언어가 있으면 400 `TRACK_INST_LYRICS_NOT_ALLOWED`다 | 가사가 비었을 때 연주곡인지, 아직 넣지 않은 것인지 구별할 수 없었다(2026-12-28 결정) |
| NUL 문자만 거절한다 | 줄바꿈과 탭이 아닌 제어 문자를 모두 거절한다. 62개다 | 화면에 보이지 않고 정상 입력에는 거의 없다. 설계 문서의 "제거 후 저장"은 보낸 값과 저장된 값이 달라져 따르지 않았다(2026-12-28 결정) |
| `Money`의 생성자가 공개다 | 생성자를 막고 `trackPrice`로만 만든다 | 규칙을 거치지 않은 금액이 생기지 않는다("판단 기록") |
| 금액의 자릿수 규칙이 `Money` 안에 있다 | `common`의 `Amounts`를 쓴다. `Money`와 통화, 가격의 범위는 음악의 domain에 남긴다 | 자릿수는 모든 서비스가 같고 가격의 규칙은 도메인마다 다르다("판단 기록") |
| 겹친 수정은 `revision`이 알아챈다 | 저장소 어댑터가 유일 조건 위반과 교착 상태도 409로 바꾼다 | 두 경우는 `revision`을 비교하기 전에 실패해 500이 됐다("판단 기록") |
| 크레딧의 수에 제한이 없다 | 50개까지다 | 요청 하나가 끝없이 커지지 않게 한다(2026-12-28 결정). 초기값이다 |
| 마이그레이션은 파일 하나다 | 둘이다. 가격 제약과 연주곡 표시다 | 연주곡 표시는 가격 제약을 커밋한 뒤에 정했다 |

#### 범위

기능은 F-M04(트랙 정보)와 F-M06(가격 설정)이다. F-M04의 권리 확인은 음원 버전에 붙으므로 음원 업로드 단계에서 한다. 트랙은 판매·소장·재생의 최소 단위다(BR-M01).

| API | 하는 일 | 트랙의 메서드 |
| --- | --- | --- |
| `POST /music/tracks` | 요청한 창작자의 트랙을 만든다. 처음 상태는 DRAFT다 | 생성 규칙 |
| `PATCH /music/tracks/{trackId}` | 소유 창작자가 트랙 정보를 고친다. 크레딧을 보내면 전체를 바꾼다 | `updateInfo`, `replaceCredits` |
| `POST /music/tracks/{trackId}/prices` | 소유 창작자가 새 가격 버전을 더한다. 있던 버전은 고치지 않는다 | `addPrice` |
| `GET /music/tracks/{trackId}` | 트랙을 조회한다. 설계 문서의 API 초안에는 없고 `MusicTrackView`는 API 모델에 있다. 등록한 결과를 확인하려면 필요하다. 공개된 트랙은 누구나 보고, 나머지 상태는 소유 창작자에게만 보인다. 다른 사람에게는 404다 | 없음 |

이 단계에서 다루지 않는 것: 게시 상태 전이(`hide`, `unhide`, `takeDown`, `restore`), 음원 버전 바꾸기(`switchAudioVersion`), 발매(`publishWith`), 권리 확인, 이벤트 발행(`MusicTrackPriceChanged`는 outbox가 있어야 한다). 그래서 이 단계에서 트랙은 DRAFT로만 있다.

시작할 때 이미 있던 것:

| 곳 | 있던 것 |
| --- | --- |
| 엔터티 | `MusicTrack`, `MusicTrackCredit`, `MusicTrackPriceVersion`. 필드와 매핑만 있고 팩토리와 행위 메서드가 없었다. 목록은 읽기 전용으로 내준다 |
| 값 객체 | `Money`(`trackPrice`는 KRW, 100원 이상, 소수 둘째 자리까지), `Isrc`(하이픈을 뺀 12자, 형식 검사). 위반은 `IllegalArgumentException`이었다 |
| API 모델 | `CreateTrackRequest`, `UpdateTrackRequest`, `TrackCreditRequest`, `AddTrackPriceRequest`와 Command, Info, View, Response(PR #36) |
| DB 제약 | 아래 표 |

시작할 때 DB가 막고 있던 것(기준 마이그레이션):

| 제약 | 뜻 |
| --- | --- |
| `uq_music_track_isrc`, `ck_music_track_isrc_format` | ISRC는 플랫폼 안에서 하나뿐이고 형식에 맞다 |
| `ck_music_track_lyrics_length` | 가사는 2만 자 이하다 |
| `ck_music_track_listed_has_versions` | SCHEDULED·PUBLISHED·HIDDEN이면 현재 음원 버전과 현재 가격 버전이 있다 |
| `ck_music_track_published_has_published_at` | PUBLISHED·HIDDEN·TAKEN_DOWN이면 처음 공개된 시각이 있다 |
| `fk_music_track_primary_artist_id`, `fk_music_track_genre_code` | 대표 아티스트와 장르는 등록된 것이다 |
| `uq_music_track_credit_track_role_name` | 한 트랙에서 같은 역할과 표기 이름의 크레딧은 하나다 |
| `ck_music_track_price_version_min_price`, `ck_music_track_price_version_currency` | 가격은 100원 이상이고 통화는 KRW다 |
| `uq_music_track_price_version_track_effective_at` | 한 트랙에서 같은 시행 시각의 가격 버전은 하나다 |
| `revision`(낙관적 잠금) | 같은 트랙의 수정이 겹치면 늦은 쪽이 실패한다. 다만 크레딧만 바뀌면 `revision`이 오르지 않아 막히지 않았다(2026-12-27에 시험으로 확인했다). 크레딧 목록에 `@OptimisticLock(excluded = false)`를 붙여 막았다 |

그때 DB가 막지 않던 것(기준 마이그레이션에서 확인했다, 2026-12-27). 둘 다 이 단계의 마이그레이션에서 막았다(아래 "마이그레이션").

- 현재 가격 버전이 같은 트랙의 것인지. `fk_music_track_current_price_version_id`는 가격 버전의 `id`만 본다. 다른 트랙의 가격 버전을 가리켜도 DB는 받았다.
- 가격 버전을 고치거나 지우는 SQL. 막는 트리거가 없다. 엔터티의 `@Immutable`은 Hibernate가 바뀐 값을 저장하지 않게 할 뿐이다.

갈리던 것 가운데 정한 것(2026-12-27):

| 정한 것 | 고른 안 | 다른 안 | 이유 |
| --- | --- | --- | --- |
| 가격 상한 | **100만 원**을 초기값으로 둔다 | 다른 금액 | 앞서 적은 기본안 "상한 없음"은 쓸 수 없다. 10경 원부터 DB가 거부해 500이 된다. 금액의 크기는 정책이라 직접 정한다. 100만 원은 0을 더 붙인 실수를 막으려고 고른 초기값이다 |
| 원 단위 | **1원 단위만** 받는다 | 소수 둘째 자리까지 받는다(지금) | 지금은 100.5원이 통과한다. 원화에는 없는 금액이다 |
| 지금과 같은 금액을 다시 보낼 때 | **새 버전을 만들지 않고** 현재 버전을 돌려준다(200) | 새 버전을 만든다, 409로 거절한다 | 응답을 못 받아 다시 보낸 요청이 버전을 늘리지 않는다. 버전이 늘면 장바구니에 담긴 버전과 달라져, 금액이 같은데도 가격을 다시 확인받게 될 수 있다 |
| DB에서도 막을지 | **막는다.** 복합 외래 키와 트리거 | 애플리케이션에서만 막는다 | 저장소의 첫 트리거라 팀에 알릴 일이다. `music/domain/package-info.java`와 커밋 메시지에 적었다(2026-12-28) |
| 값을 비우는 방법 | **빈 문자열이면 지운다.** ISRC, 언어, 장르, 가사 | 비우기 없이 간다(앞서 적은 기본안) | ISRC는 플랫폼에서 하나뿐이다. 잘못 넣고 지우지 못하면 진짜 주인이 등록하지 못한다. 장르 목록을 빈 배열로 지우는 지금 규칙과 같은 모양이다 |
| 업로드·전처리 중의 잠금 | **트랙 전체를 막는다.** 제목, 크레딧, 가격도 바꾸지 못한다 | 음원에 걸린 일만 막는다(추천했던 안) | 직접 정했다. 올리자마자 바로 들을 수 있어야 하는 것은 아니니 처리 중에는 확실히 잠근다. 만드는 때는 음원 업로드 단계다. "단계 5 이후"의 "처리 중의 잠금" |

#### 가격의 불변식

| # | 불변식 | 지키는 곳 | 어긋나면 |
| --- | --- | --- | --- |
| P1 | 가격 버전은 만든 뒤 바뀌지 않고 지워지지 않는다 | domain(바꾸는 메서드 없음), JPA `@Immutable`, **DB 트리거(새로)** | DB가 거부 |
| P2 | 현재 가격은 그 트랙의 가격 버전이다 | domain(`addPrice`만 옮긴다), **DB 복합 외래 키(새로)** | DB가 거부 |
| P3 | 가격 추가와 현재 가격 이동은 함께 일어나거나 둘 다 일어나지 않는다 | domain(한 메서드), 트랜잭션 | 되돌림 |
| P4 | 가격은 100원 이상, 상한 이하, 1원 단위, KRW다 | 요청 검증, domain(`Money.trackPrice`), DB CHECK | 범위를 벗어나면 400 `VALIDATION_FAILED`, 1원보다 작은 단위면 400 `TRACK_PRICE_INVALID` |
| P5 | 같은 트랙의 변경이 겹치면 하나만 확정된다 | 낙관적 잠금(`revision`), 저장소 어댑터 | 409 `TRACK_EDIT_CONFLICT` |
| P6 | 새 버전의 시행 시각은 앞 버전보다 뒤다 | domain | 앞 버전보다 1마이크로초 뒤로 맞춘다 |
| P7 | 가격은 소유 창작자만 정한다 | application, 기록은 `created_by_creator_id` | 403 `TRACK_NOT_OWNED` |
| P8 | 현재 가격과 금액이 같으면 버전이 늘지 않는다 | domain | 현재 버전을 돌려준다 |

- **무엇이 현재 가격인가**: `current_price_version_id`가 정한다. 시행 시각은 기록이다. 시각으로 고르면 서버마다 시계가 다를 때 답이 달라질 수 있다.
- **시행 시각은 마이크로초로 자른 뒤 저장한다.** 자르지 않으면 방금 받은 응답과 다시 읽은 값이 다르다(시험에서 `.123456789`가 `.123457`로 저장됐다).
- **정책 버전이 달라졌을 때**: 금액이 같아도 정책 버전이 다르면 새 버전을 만든다. 어떤 정책으로 정한 가격인지가 기록이기 때문이다.
- **임시 정책 버전의 뒤처리**: 고칠 수 없는 기록에 임시 값이 남는다. 알아볼 수 있는 고정 UUID를 쓰고, 출시 전에 개발 데이터를 비운다.

#### 만들기 전에 시험한 것

저장소를 복사한 곳에서 그때의 엔터티와 마이그레이션으로 돌렸다(Spring Boot 4.2.0, PostgreSQL 16). CI의 PostgreSQL 17로는 돌리지 않았다.

| 시험 | 그때 | 고친 뒤 |
| --- | --- | --- |
| 트랙 1의 현재 가격으로 트랙 2의 가격을 지정한다(SQL) | 받아들인다 | 거부한다 |
| 가격 버전의 금액을 고치거나 지운다(SQL) | 1,000원이 9,999원이 되고, 지워진다 | 둘 다 거부한다 |
| 같은 트랙의 가격을 5건씩 네 번 동시에 바꾼다 | 네 번 모두 하나만 성공, 버전 4개 | 같다 |
| **크레딧만 동시에 두 요청이 바꾼다** | **둘 다 성공하고 두 목록이 섞인다** | 하나만 성공한다 |
| `100.5` | 받아들인다 | 거부한다(검사 순서만 따로 돌려 봤다) |
| `1e10000000`(열 글자) | 받아들이고 계산에 3.8초가 걸린다 | 1밀리초 안에 거부한다(위와 같다) |

- **크레딧**: `revision`이 있으니 막힐 것으로 적었는데 실제로는 아니었다. 크레딧만 바뀌면 Hibernate가 `revision`을 올리지 않는다. 크레딧 목록에 `@OptimisticLock(excluded = false)`를 붙이면 막힌다. 다만 순서나 아티스트만 바뀌면 그것만으로는 오르지 않는다(2026-12-28에 시험으로 확인했다). 목록을 비웠다가 다시 채워야 한다.
- **아주 큰 금액**: 짧은 요청 하나로 서버를 붙잡을 수 있다. 상한 검사를 자릿수 맞추기보다 먼저 한다.
- **겹친 수정의 오류**: 공통 오류 처리는 낙관적 잠금 실패를 모르므로 500이 된다(코드로 확인). 저장소 어댑터에서 409로 바꿨다.
- **트리거가 막지 못하는 것**: `TRUNCATE`와 DB 소유자가 트리거를 끄는 것. 실수를 막는 장치이지 권한 통제는 아니다.

#### 트랙 정보의 규칙

| 규칙 | 지키는 곳 | 어긋나면 |
| --- | --- | --- |
| 처음 상태는 DRAFT, 소유 창작자는 바뀌지 않는다 | domain, `updatable = false` | 해당 없음 |
| 요청자는 창작자다 | application | 403 `CREATOR_REQUIRED` |
| 대표 아티스트가 있고 요청자의 것이다 | application, DB 외래 키 | 404 `ARTIST_NOT_FOUND`, 403 `ARTIST_NOT_OWNED` |
| 제목은 보이는 글자가 하나 이상, 200자 이하 | 요청 검증, domain, DB | 400 `VALIDATION_FAILED`, `TRACK_TITLE_INVALID` |
| 가사는 2만 자 이하 | 요청 검증, domain, DB CHECK | 400 `VALIDATION_FAILED`, `TRACK_LYRICS_INVALID` |
| 연주곡에는 가사와 가사 언어가 없다 | domain, DB CHECK | 400 `TRACK_INST_LYRICS_NOT_ALLOWED` |
| ISRC는 형식에 맞고 플랫폼에서 하나뿐이다 | 요청 검증, domain(`Isrc`), application, DB | 400 `VALIDATION_FAILED`, `ISRC_INVALID`, 409 `ISRC_DUPLICATED` |
| 새로 고르는 장르는 활성이다(BR-M22) | application, DB 외래 키 | 400 `GENRE_NOT_SELECTABLE` |
| 크레딧은 50개까지이고 같은 역할과 표기 이름이 겹치지 않는다. 표기 이름에 보이는 글자가 있다 | 요청 검증(개수, 이름), domain, DB 유일 인덱스(겹침) | 400 `VALIDATION_FAILED`, `TRACK_CREDIT_INVALID` |
| 크레딧이 가리키는 아티스트가 있다. 남의 아티스트도 된다 | application, DB 외래 키 | 400 `TRACK_CREDIT_ARTIST_NOT_FOUND` |
| 트랙이 있고, 수정은 소유 창작자만 한다 | application | 404 `TRACK_NOT_FOUND`, 403 `TRACK_NOT_OWNED` |

한 항목에 코드가 둘이면 요청 검증이 먼저 `VALIDATION_FAILED`로 막고, 뒤의 것은 domain의 마지막 방어다. 겹친 크레딧은 요청 검증이 보지 않으므로 `TRACK_CREDIT_INVALID`가 나간다.

제목, 가사, 표기 이름은 줄바꿈과 탭이 아닌 제어 문자를 요청 검증(`@StorableText`)과 domain에서 거절한다. ISRC, 언어, 장르는 형식 검사가 거른다. 제어 문자 가운데 NUL(U+0000)은 PostgreSQL이 담지 못해서 조회 조건으로 넘기기만 해도 500이 된다.

#### API와 메서드

모든 쓰기는 임시 헤더 `creatorId`를 받는다.

| API | 성공 | 하는 일 |
| --- | --- | --- |
| `POST /music/tracks` | 201 | DRAFT 트랙을 만든다. 가격은 받지 않는다 |
| `PATCH /music/tracks/{trackId}` | 200 | 보낸 항목만 바꾼다. 빈 문자열은 지운다. 크레딧은 보내면 전체를 바꾼다 |
| `POST /music/tracks/{trackId}/prices` | 201, 같은 금액이면 200 | 가격 버전을 더하고 현재 가격을 옮긴다 |
| `GET /music/tracks/{trackId}` | 200 | 트랙과 현재 가격을 준다 |

API 모델(PR #36)에서 바꾼 것: `AddTrackPriceRequest`와 Command에서 `effectiveAt`을 뺐다. 트랙의 요청과 응답에 `inst`를 더했다. 트랙 응답에 `price`(버전 식별자, 금액, 통화, 시행 시각)를 더했다. 없으면 null이다. 넷은 같은 가격 버전에서 함께 나오고 가격 버전은 바뀌지 않으므로 버전과 금액이 어긋나지 않는다.

| 메서드 | 하는 일 |
| --- | --- |
| `create(소유 창작자, 대표 아티스트, 트랙 정보, 크레딧)` | DRAFT 트랙을 만든다 |
| `updateInfo(트랙 정보)` | 만들 때와 같은 검사를 쓴다 |
| `replaceCredits(크레딧 목록)` | 남길 것은 두고 바뀐 것만 넣고 뺀다. 지웠다 다시 넣으면 유일 조건에 걸린다 |
| `addPrice(가격, 정책 버전, 시각)` | P1~P3, P6, P8을 지키며 현재 버전을 돌려준다 |

`addPrice`는 같은 금액인지 보려고 가격 목록을 읽는다(SELECT 하나). 트랙 하나의 가격 버전이 수십 개 수준이라고 보고 단순한 쪽을 골랐다.

#### 마이그레이션

새 파일 둘이다. 기존 파일은 고치지 않았다.

`V20261228_1__music_track_price_integrity.sql`:

- `music_track_price_version`에 `(track_id, id)` 유일 조건을 더한다. 복합 외래 키가 가리킬 대상이다.
- `music_track`의 현재 가격 외래 키를 `(id, current_price_version_id)`로 바꾼다.
- 가격의 상한과 원 단위 CHECK를 더한다.
- 가격 버전의 UPDATE와 DELETE를 거부하는 트리거를 더한다. 이 저장소의 첫 DB 트리거다.

`V20261228_2__music_track_inst.sql`:

- `music_track.is_inst`를 더한다. 있던 트랙은 연주곡이 아닌 것으로 둔다.
- 연주곡이면 가사와 가사 언어가 없다는 CHECK를 더한다.

되돌리려면 트리거와 제약, 컬럼을 지우고 외래 키를 원래대로 만드는 새 파일을 더한다. ERD는 아직 고치지 않았다. 가격을 저장한 뒤 `DELETE`로 정리하는 테스트는 트리거에 걸리므로 트랜잭션을 되돌린다. 테스트용 DB에서 트랙을 비울 때는 `TRUNCATE music_track CASCADE`를 쓴다. 가격 테이블만 비우는 `TRUNCATE`는 외래 키 때문에 거부된다(PostgreSQL 16에서 확인했다, 2026-12-28).

#### 테스트의 계획

만들기 전에 적은 계획이다. 실제로 확인한 것은 "결과"에 있다.

| 무엇을 | 어떻게 |
| --- | --- |
| P1, P2 | SQL로 직접 고치고, 지우고, 다른 트랙의 가격을 가리켜 거부되는지 본다 |
| P3 | 저장이 실패하게 만들고 현재 가격이 그대로인지 본다 |
| P4 | 99, 100, 상한, 상한+1, 100.5, 음수, `1e10000000`. 마지막은 시간도 잰다 |
| P5 | 가격끼리, 크레딧끼리, 가격과 제목을 동시에 보낸다. 409만 나오고 500이 없어야 한다 |
| P6 | 시계를 앞 버전보다 뒤로 돌려 놓고 추가한다 |
| P8 | 같은 금액을 두 번 보내 버전 수를 센다 |
| 주문이 읽는 값 | 가격을 계속 바꾸는 동안 조회를 반복해 버전과 금액이 짝이 맞는지 본다 |
| 테스트의 검증 | 단계 3처럼 규칙을 하나씩 일부러 깨서 테스트가 잡는지 본다 |

만들 때 살핀 점이다. 이 코드를 고칠 때도 지켜야 한다.

- 새 트랙과 첫 가격 버전을 한 트랜잭션에서 만들면 저장한 뒤에 현재 가격 버전을 가리킨다. 가리킨 채로 저장하면 외래 키에 걸린다("팩토리와 저장에서 지킬 규칙").
- 크레딧을 지우고 같은 역할과 표기 이름으로 다시 넣으면 유일 조건에 걸린다. Hibernate가 INSERT를 DELETE보다 먼저 내보내기 때문이다. 남길 것은 남기고 바뀐 것만 넣고 뺀다.
- 자식 엔터티(`MusicTrackCredit`, `MusicTrackPriceVersion`)의 생성자와 변경 메서드에는 `public`을 붙이지 않는다("애그리거트 경계 점검").
- "보이는 글자"(`VisibleCharacters`)와 제어 문자(`ControlCharacters`) 검사는 아티스트와 트랙이 함께 쓴다. 기준을 바꾸면 둘 다 바뀐다.
- 트랙을 바꾸는 요청은 모두 한곳(`MusicTrackCommandService`의 `trackToEdit`)을 지난다. 음원 업로드 단계에서 처리 중인지의 확인을 그 한곳에 더한다.

### 단계 5 이후

| 기능 | API 초안 | 직접 쓸 것 | 먼저 필요한 것 |
| --- | --- | --- | --- |
| 장르 관리 (F-M19, 관리자) | `POST /admin/music/genres`, `PATCH /admin/music/genres/{code}` | 장르의 `register`, `rename`, `reorder`, `deactivate`, `activate` | 관리자 권한 확인 |
| 릴리스·발매 (F-M02, F-M07) | `POST /music/releases`, `PUT /music/releases/{releaseId}/tracklist`, `POST /music/releases/{releaseId}/publish` | Release의 행위와 게시 상태 전이, 발매 조건 | 트랙, 음원 버전 |
| 음원 업로드 (F-M03, F-M05) | `POST /music/tracks/{trackId}/audio-versions` | AudioVersion의 처리 상태 전이, 미리듣기 구간 | 외부 저장소, Kafka, 변환 워커 |
| 재생 (F-M09, F-M11) | `POST /music/tracks/{trackId}/playback` | 재생 자격, 재생 허가 | 주문 서비스의 이용권 이벤트 |

다른 서비스를 부르는 곳도 포트를 거친다(2026-12-26 결정). 쓰는 쪽은 포트(인터페이스)만 알고, WebClient를 쓰는 구현은 infrastructure의 어댑터에 둔다. 저장소와 같은 이유다. 처음 쓰는 곳은 아티스트 등록의 창작자 확인(user-service)이다. 포트는 그것을 쓰는 계층(대개 application)에 두고, 메서드는 우리 타입(식별자, record)만 주고받는다. `Mono`나 HTTP 응답 타입은 어댑터 밖으로 내보내지 않는다. WebClient처럼 바깥 기술의 의존성이 필요해지면 모두 이 방식으로 분리한다. content-service의 `build.gradle`에는 아직 WebClient용 의존성이 없고, 저장소에 서비스 사이를 부르는 코드도 없다. 처음 쓸 때 좌표를 확인해 넣는다.

API 초안 전체는 `음악_기능_및_흐름_정의` 3장에 있다. 불변식의 목록은 아래 "애그리거트별 불변식 목록"에 있다.

### 처리 중의 잠금

2026-12-27에 정했다. 만드는 때는 음원 업로드 단계다.

음원이 처리되는 동안에는 트랙 전체를 잠근다.

- **잠금의 뜻**: DB 행을 몇 분 동안 잡아 두는 것이 아니라 상태로 막는다. 처리 중은 음원 버전이 `UPLOAD_PENDING`, `UPLOADED`, `VALIDATING`, `TRANSCODING`인 때다.
- **넣는 때**: 음원 업로드 단계. 단계 4에는 음원 버전이 없어서 막을 것이 없었다. 대신 트랙을 바꾸는 요청이 모두 한곳(`trackToEdit`)을 지나게 만들어 두었다. 그 한곳에만 확인을 더하면 된다.

| 처리 중에 | 막나 |
| --- | --- |
| 제목·가사·장르 같은 트랙 정보, 크레딧, **가격** 바꾸기 | 막는다(409) |
| 같은 트랙에 새 음원 올리기 | 막는다(409). DB의 부분 유일 인덱스로도 막는다 |
| 미리듣기 구간, 권리 확인 바꾸기 | 막는다(409) |
| 발매, 예약, 음원 교체 | 막는다(409) |
| 조회 | 막지 않는다 |
| 판매 중지, 관리자 게시 중단 | **막지 않는 것을 추천한다("정할 것"의 직접 32번).** 권리 침해 신고를 처리가 끝날 때까지 미룰 수 없다. 업로드 단계의 설계에서 확인받는다 |

**겹친 요청에도 지켜지게 하는 조건 두 가지.** 상태를 보고 막는 것만으로는 "확인한 직후에 업로드가 시작되는" 틈이 남는다. 저장소를 복사한 곳에서 시험했다(PostgreSQL 16).

| 만드는 방법 | 가격 변경이 상태를 읽는 도중에 업로드가 시작되면 | 가격 변경이 커밋하기 직전에 업로드가 시작되면 |
| --- | --- | --- |
| 트랙을 먼저 읽는다. 업로드 시작이 `revision`을 올리지 않는다 | 막힌다 | **뚫린다.** 처리 중인데 가격이 바뀐다 |
| 상태를 먼저 읽는다. 업로드 시작이 `revision`을 올린다 | **뚫린다** | 막힌다 |
| **트랙을 먼저 읽고, 업로드 시작이 `revision`을 올린다** | 막힌다 | 막힌다 |

그래서 업로드 시작은 트랙의 `revision`을 올리고, 트랙을 바꾸는 요청은 트랙을 먼저 읽은 뒤에 처리 중인지 확인한다.

**잠금은 반드시 풀려야 한다.** 트랙 전체를 잠그므로 풀리지 않으면 제목도 고칠 수 없다. 업로드 단계에서 두 가지를 함께 만든다.

- `UPLOADED`에서 `FAILED`로 가는 길. 설계 문서 6.1에 없다. 워커가 시작하지 못하면 영영 잠긴다.
- 업로드를 하다가 그만둔 경우. `UPLOAD_PENDING`은 업로드 주소의 만료 시각(`upload_expires_at`)이 지나면 잠금으로 치지 않거나, 창작자가 취소할 수 있어야 한다.

### 음원 업로드와 변환의 틀

2026-12-26에 정했다. 구현은 위 표의 음원 업로드에서 한다. 설계 문서(`음악_서비스_고도화_정의` G4, `음악_기능_및_흐름_정의` 5.1)의 방식을 따르되 작업 큐를 SQS에서 Kafka로 바꾼다.

정한 것:

- 파일은 API 서버를 거치지 않는다. 서버가 업로드 URL을 주고 화면이 격리 버킷에 직접 올린다. 설계 문서 그대로다. 음원이 최대 500MB라 서버를 거치면 게이트웨이와 content-service가 연결과 메모리를 오래 붙잡는다.
- S3 코드는 content-service 안의 공용 패키지에 포트와 어댑터로 둔다. `common` 모듈이나 별도 공유 모듈로 만들지 않는다. 음악과 웹소설이 같이 쓴다. 지금 ERD에서 파일 키 컬럼이 있는 테이블은 content-service에만 있다(음악 테이블과 `unit_assets`).
- 메시지 브로커는 Kafka다. 변환 작업의 요청과 결과도 Kafka로 주고받는다. 설계 문서가 제안한 SQS는 쓰지 않는다. 메시징을 두 종류로 운영하지 않으려는 것이다.
- 진실은 `music_audio_version.status`다. 이벤트는 처리를 재촉하는 신호다. 이벤트가 사라지면 늦어질 뿐 잃지 않게 만든다.
- 이벤트 유실에는 네 겹으로 대응한다.
  - outbox: 상태 변경과 이벤트 기록을 한 트랜잭션에 넣는다. DB 저장과 Kafka 전송은 한 트랜잭션으로 묶을 수 없어서다.
  - inbox: 받은 이벤트 식별자를 적어 두고 같은 이벤트는 한 번만 반영한다. Kafka는 같은 메시지를 두 번 줄 수 있다.
  - 시도 한도: `attempt_count`를 넘으면 `FAILED`로 두고 관리자 재처리로 다시 시작한다.
  - 정리 작업: 스케줄러가 멈춰 있는 상태를 주기적으로 훑는다.
- 변환 워커는 content-service와 다른 모듈, 다른 이미지로 둔다. 나중에 AI 서비스를 붙일 생각이라 처음부터 나눈다.
- 워커의 중간 보고는 상태만 바꾼다(`startValidation`, `startTranscoding`). 완료와 반려의 보고만 inbox에 적고 한 번 반영한다.
- 상태 전이는 설계 문서 6.1의 그림대로만 받는다. 느슨하게 두지 않는다. 아래 "상태 전이"에 있다.
- 미리듣기 구간이 실제 길이와 맞지 않으면 반려한다. 서버가 구간을 줄여 주지 않는다. 반려 사유 `PREVIEW_OUT_OF_RANGE`를 더했다.
- 화면이 1차로 막는다. 서버의 검사와 별개로, 화면이 올리기 전에 파일 형식, 크기, 길이, 미리듣기 구간을 검사해야 한다. 서버의 검사는 그대로 둔다. 아래 "화면의 1차 방어"에 있다.
- 업로드는 단일 PUT으로 한다. 크기는 파일이 도착한 뒤에 신고한 크기와 비교한다.

흐름이다. 3번의 완료 API와 8번의 조회 방식은 초안이다("정할 것"의 직접 12, 14번).

1. 화면이 음원 버전을 만든다. content-service가 `UPLOAD_PENDING` 행을 만들고 업로드 URL을 돌려준다.
2. 화면이 격리 버킷에 파일을 올린다.
3. 화면이 완료를 알린다. content-service가 버킷에서 파일을 확인하고, 한 트랜잭션으로 상태를 `UPLOADED`로 바꾸고 `outbox_events`에 변환 요청을 적는다.
4. content-service의 릴레이가 outbox의 보내지 않은 행을 Kafka의 변환 요청 토픽으로 보내고 `published_at`을 채운다.
5. 워커가 변환 요청 토픽을 구독한다. 파일을 내려받아 검증, 측정, 지문 추출, 변환을 하고 재생본을 배포 버킷에 올린다. 검증을 시작할 때와 변환을 시작할 때 중간 보고를 변환 결과 토픽으로 보낸다.
6. 워커가 결과를 변환 결과 토픽으로 보낸다. 성공이면 측정값과 지문, 실패면 사유다. 보낸 뒤에 요청 메시지를 처리 완료로 표시한다.
7. content-service가 변환 결과 토픽을 구독한다. 한 트랜잭션으로 `inbox_events`에 이벤트 식별자를 적고 상태와 측정값을 저장한 뒤 지문을 비교한다.
8. 화면은 상태 조회 API로 결과를 확인한다.

| 이벤트 | 발행 | 구독 | 비고 |
| --- | --- | --- | --- |
| 변환 요청 | content-service (outbox) | 워커 | 워커는 inbox가 없다. 같은 요청을 다시 처리해도 결과가 같아야 한다 |
| 변환 결과 | 워커 | content-service (inbox) | 워커는 DB가 없어 outbox가 없다. 결과를 보낸 뒤 죽으면 같은 결과가 두 번 올 수 있고, inbox와 상태 전이 검증이 거른다 |
| 발매, 테이크다운 등 | content-service (outbox) | 필요한 서비스 | 타입은 "도메인 이벤트 타입"에 있다 |
| 이용권 부여 | order-service | content-service (inbox) | 재생 자격에 반영한다 |

역할:

- 워커는 파일에 대한 사실만 보고한다. 형식, 길이, 음량, 지문, 또는 검증 실패 사유다. DB를 고치지 않는다.
- 상태 변경, 지문 비교, 발매 가능 여부는 content-service가 정한다.
- Spring 이벤트는 같은 프로세스 안에서만 쓴다. 워커나 다른 서비스로 가는 이벤트에는 쓰지 않는다. 웹훅은 쓰지 않는다.
- 분석 도구는 설계 문서의 기술 선택표대로다(Apache Tika, ffprobe, FFmpeg ebur128, Chromaprint `fpcalc`). AI 서버는 쓰지 않는다.

정리 작업이 보는 것:

- `UPLOAD_PENDING`인데 `upload_expires_at`이 지난 행. 버킷에 파일이 있으면 `UPLOADED`로 바꾸고, 없으면 `REJECTED`(사유 `UPLOAD_EXPIRED`)로 바꾼다. 화면의 완료 호출이 빠진 경우가 여기서 구제된다.
- `UPLOADED`, `VALIDATING`, `TRANSCODING`에 오래 머문 행. 변환 요청을 다시 발행하고 `attempt_count`를 올린다.
- 인스턴스가 여러 개면 겹치지 않게 잠근다.

상태 전이. 워커의 보고를 받아 부르는 메서드는 넷이고, 설계 문서 6.1의 그림에 있는 전이만 받는다.

| 메서드 | 전이 | 그 밖의 상태에서 |
| --- | --- | --- |
| `startValidation()` | `UPLOADED` → `VALIDATING` | 이미 시작했거나 끝난 버전이면 지나간다. 파일이 도착하기 전이면 예외 |
| `startTranscoding()` | `VALIDATING` → `TRANSCODING` | 이미 변환 중이거나 끝난 버전이면 지나간다. 검증을 거치지 않았으면 예외 |
| `complete(...)` | `TRANSCODING` → `READY` | 예외 |
| `reject(사유)` | `VALIDATING` → `REJECTED` | 예외 |

- 앞의 둘이 지나간 단계의 보고를 받아 주는 것은 워커가 다시 시도하면 같은 보고가 또 오기 때문이다. 뒤로 가는 전이는 없다.
- 재생본은 `complete`에서만 추가한다. `complete`가 `TRANSCODING`에서만 되므로 "재생본은 TRANSCODING에서만 추가한다"는 규칙이 그대로 맞는다.
- 이미 끝난 버전(`READY`, `REJECTED`, `FAILED`)에 늦게 온 완료·반려 보고는 application이 버린다. 다시 시도한 워커의 결과가 뒤늦게 오는 경우다.
- 업로드 만료와 크기 불일치(`UPLOAD_PENDING` → `REJECTED`)는 워커의 보고가 아니라 완료 API와 정리 작업이 하는 다른 경로다.

화면의 1차 방어. 서버의 검사와 별개로 화면이 올리기 전에 먼저 막아야 한다. 방어는 두 겹이고 어느 한쪽이 다른 쪽을 대신하지 않는다.

- 화면만 있으면 화면을 거치지 않은 요청을 막지 못한다. 그래서 서버가 같은 규칙을 다시 본다.
- 서버만 있으면 창작자는 최대 500MB를 다 올리고 변환을 기다린 뒤에야 반려를 안다. 그래서 화면이 올리기 전에 먼저 본다.
- 화면의 검사에 걸리면 업로드 URL을 요청하지 않고 그 자리에서 이유를 보여 준다.
- 화면은 확장자를 파일 이름에서, 크기를 파일 정보에서, 길이를 브라우저가 읽은 오디오 정보에서 얻는다.

| 항목 | 화면에서 | 서버에서 | 어긋나면 |
| --- | --- | --- | --- |
| 파일 형식 | 확장자가 WAV, FLAC, AIFF, MP3인지 | 워커가 매직 바이트와 디코딩으로 판별한다 | `UNSUPPORTED_FORMAT`, `CORRUPTED_FILE` |
| 파일 크기 | 500MB 이하인지 | content-service가 도착한 파일의 크기를 신고한 크기와 비교한다 | `FILE_TOO_LARGE` |
| 길이 | 30초~20분인지 | 워커가 디코딩해서 잰다 | `DURATION_OUT_OF_RANGE` |
| 미리듣기 구간 | 15~60초, 길이의 절반 이하, 곡 안인지 | 워커가 잰 길이로 다시 본다 | `PREVIEW_OUT_OF_RANGE` |
| 샘플레이트, 채널 수 | 보지 않는다 | 워커가 본다 | `UNSUPPORTED_AUDIO_SPEC` |

- 화면이 길이를 읽지 못하는 파일이면 길이와 미리듣기 구간의 검사는 건너뛰고 서버에 맡긴다.
- 미리듣기 구간의 반려 사유는 `PREVIEW_OUT_OF_RANGE`다. `MusicAudioRejectionReason`과 `ck_music_audio_version_rejection_reason`을 같이 바꿨다(커밋 `a20192f`, `V20261226_1__music_audio_preview_rejection.sql`). 이슈 #37, PR #38로 `dev`에 병합했다(`6008327`).
- 지금은 그 사유를 저장할 수 있게만 했다. 실제로 반려하는 코드는 워커와 `MusicAudioVersion.reject`가 생길 때 들어간다.
- 워커가 구간을 보려면 변환 요청 메시지에 미리듣기 구간이 들어 있어야 한다.

초안으로 둔 것(정하지 않았다):

- 워커는 내려받기와 올리기만 하므로 자기 모듈에 작은 저장소 코드를 따로 둔다. content-service의 포트(업로드 URL 발급, 객체 확인, 복사, 삭제)와 겹치는 것은 클라이언트 설정뿐이다.
- 메시지 형식은 문서로 고정하고 content-service와 워커가 각자 record를 둔다.
- AI 서비스는 같은 토픽을 다른 소비자 그룹으로 구독해서 붙인다. 워커와 content-service의 코드는 바뀌지 않는다.
- 그 밖의 것은 "정할 것"의 직접 10~12, 14, 15번과 팀 항목에 있다.

설계 문서와 다른 곳: `음악_기능_및_흐름_정의` 5.1의 흐름도와 `음악_서비스_고도화_정의`의 기술 선택표는 아직 SQS와 버킷 이벤트로 적혀 있다. 남은 항목이 정해지면 고친다.

## 정한 것

| 날짜 | 결정 | 기록 |
| --- | --- | --- |
| 12-22 | 음악 테이블 이름은 단수형 | 설계 문서 원칙 7 |
| 12-23 | 장르는 기준 정보 테이블. 아티스트 장르는 최대 3개 | BR-M22 |
| 12-24 | 식별자는 객체를 만들 때 넣는다(`UuidV7`, `AssignedIdEntity`) | PR #13, 커밋 `95e57a7` |
| 12-24 | 금액은 `BigDecimal`, 컬럼은 `numeric(19,2)`. 자릿수는 12-25에 확정했다 | PR #13, 커밋 `3f1bd0a` |
| 12-25 | 기능 단위로 진행한다 | 이 문서 "진행 방식" |
| 12-25 | 테이블은 Flyway로 만들고 JPA는 `validate`. 파일 이름은 `V<YYYYMMDD>_<순번>__<도메인>_<설명>.sql`. 테스트용 DB는 Testcontainers | 이슈 #20 |
| 12-25 | enum 컬럼은 `varchar(255)`와 CHECK. 값의 기준은 Java enum | 이슈 #20, 설계 문서 원칙 10 |
| 12-25 | 장르 초기 목록은 마이그레이션으로 넣고, 이후의 변경은 관리자 API로 한다 | 이 문서 단계 1, 이슈 #20 |
| 12-25 | 오류 응답은 RFC 9457 Problem Details에 `code`와 `errors`를 붙이고 `common` 모듈이 낸다 | 이슈 #21, PR #22 |
| 12-25 | 성공 응답은 감싸지 않는다. DTO를 그대로 돌려준다 | 이슈 #21, 커밋 `2c58a73` |
| 12-25 | 규칙 위반은 domain이 `common`의 `BusinessException`을 직접 던져 알린다 | 이슈 #21, 커밋 `2c58a73` |
| 12-25 | 로그인한 사용자는 Redis 세션으로 확인한다. 2026-12-26에 바뀌었다(아래의 "로그인 세션은 Redis에 두지 않는다") | POL-25 |
| 12-25 | 금액 타입은 모든 서비스가 `BigDecimal`, 컬럼은 `numeric(19,2)`로 맞춘다(PO 결정). 팀에는 알릴 예정이다 | 이 문서의 커밋, 설계 문서 전체 ERD 구성 원칙 10 |
| 12-25 | 이슈는 기능별로 만든다. #6은 닫았다 | 이슈 #23, #6의 닫는 댓글 |
| 12-25 | 장르 초기 목록은 15개다 | 이 문서 단계 1, 이슈 #20 |
| 12-25 | 단계 1은 PR #26이 병합된 뒤에 시작한다 | 이 문서 단계 1 |
| 12-25 | 장르 조회 응답은 감싸지 않은 배열이고 필드는 `code`, `name`, `sortOrder`다 | 이 문서 단계 2, 이슈 #24 |
| 12-25 | 게이트웨이에 `content-music-route`를 새로 만든다(`/music/**`, `/admin/music/**`) | 이 문서 단계 2, 이슈 #24 |
| 12-25 | 포인트 증감량(`point_entries.signed_points`)은 금액이 아니므로 `bigint`로 둔다 | 설계 문서 전체 ERD 구성 원칙 10 |
| 12-25 | 이 문서는 저장소에 둔다. 처음에는 `main`으로 올렸고 브랜치 흐름이 바뀌어 `dev`에 병합했다 | 이슈 #25, PR #26 |
| 12-25 | 기본 브랜치는 `dev`다. 작업 브랜치와 PR은 `dev` 기준이고 강사 리뷰는 `dev` → `main` PR에서만 받는다(팀 결정) | 이슈 #29, PR #30, CONTRIBUTING |
| 12-25 | `main`으로 열려 있던 PR #17, #18, #22, #26을 `dev`에 병합한다(PO 결정) | 병합 커밋 `ea55530`, `079aa55`, `c50c948`, `9a89ffa` |
| 12-25 | 단계 1의 SQL은 제안대로 쓴다. 범위는 음악 테이블 13개, `outOfOrder`는 끔, 재생 허가 파티션 없음, FK는 `DEFERRABLE INITIALLY IMMEDIATE` | 커밋 `2827e6c` |
| 12-26 | SQL은 엔터티 매핑을 따른다. 객체 키·경로 컬럼 9개는 `varchar(255)`, `music_artist_genre`는 PK 대신 유니크 | 커밋 `0923bcd`, 설계 문서 원칙 12 |
| 12-26 | 엔터티의 enum(Java)과 DB의 CHECK는 다른 것이다. Java enum은 애플리케이션 코드의 타입이고, CHECK는 애플리케이션 밖에서 들어오는 쓰기를 DB가 막으려고 따로 둔다 | 이 문서 단계 1, PR #34 본문, 설계 문서 원칙 11 |
| 12-26 | 매핑 테스트는 실제 PostgreSQL(Testcontainers)로 돌린다. 그래서 `./gradlew build`에 Docker가 필요하다 | 커밋 `9e0d143` |
| 12-26 | Flyway 이름 검사(`validate-migration-naming`)를 켠다. content-service에만 | 커밋 `e000776` |
| 12-26 | 저장소는 어댑터 형태로 만든다. domain에 인터페이스를 두고 infrastructure의 어댑터가 Spring Data JPA 저장소를 감싸 구현한다 | 이 문서 단계 2, 이슈 #23 |
| 12-26 | 다른 서비스 호출도 포트(인터페이스)를 거친다. WebClient를 쓰는 구현은 infrastructure에 두고, 쓰는 쪽은 인터페이스만 안다 | 이 문서 단계 4 이후, 이슈 #23 |
| 12-26 | 외부 호출 포트는 쓰는 계층(대개 application)에 두고 우리 타입만 주고받는다. `Mono`나 HTTP 응답 타입은 어댑터 밖으로 내보내지 않는다. WebClient 같은 의존성이 필요해지면 모두 이 방식으로 분리한다 | 이 문서 단계 4 이후, 이슈 #23 |
| 12-26 | 어댑터는 엔터티를 받고 돌려준다. 영속용 모델을 따로 두지 않는다 | 이 문서 단계 2, 이슈 #23 |
| 12-26 | 저장소 인터페이스에서 `Page`, `Pageable`은 필요하면 쓴다 | 이 문서 단계 2, 이슈 #23 |
| 12-26 | 요청에서 응답까지는 RequestDto → Command → 저장소 메서드 → Info 또는 View → ResponseDto로 잇는다 | 이 문서 단계 2, 이슈 #23 |
| 12-26 | 지금 있는 테이블 13개에서 DTO, Command, Info, View의 기본 틀을 한 번에 만든다. 서비스와 저장소는 기능마다 만든다 | 이 문서 "API 모델의 기본 틀", 커밋 `8a0b522`, `3c8744e` |
| 12-26 | S3 코드는 content-service 안의 공용 패키지에 포트와 어댑터로 둔다. `common` 모듈이나 별도 공유 모듈로 만들지 않는다 | 이 문서 "음원 업로드와 변환의 틀", 이슈 #23 |
| 12-26 | 메시지 브로커는 Kafka다. 변환 작업의 요청과 결과도 Kafka로 주고받는다. 설계 문서의 SQS 제안을 바꾼다 | 이 문서 "음원 업로드와 변환의 틀", 이슈 #23 |
| 12-26 | 이벤트 유실은 outbox, inbox, 시도 한도, 정리 작업(스케줄러)으로 대응한다. 진실은 `music_audio_version.status`다 | 이 문서 "음원 업로드와 변환의 틀", 이슈 #23 |
| 12-26 | 변환 워커는 content-service와 다른 모듈, 다른 이미지로 둔다. 나중에 AI 서비스를 붙일 것을 고려했다 | 이 문서 "음원 업로드와 변환의 틀", 이슈 #23 |
| 12-26 | 워커의 중간 보고는 상태만 바꾸고, 완료와 반려의 보고만 inbox에 적어 한 번 반영한다. 상태 전이는 설계 문서 6.1의 그림대로만 받는다 | 이 문서 "음원 업로드와 변환의 틀"의 상태 전이, 이슈 #23 |
| 12-26 | 미리듣기 구간이 실제 길이와 맞지 않으면 반려한다(반려 사유 추가). 화면이 파일 형식, 크기, 길이, 미리듣기 구간을 먼저 검사한다 | 이 문서 "음원 업로드와 변환의 틀"의 화면의 1차 방어, 이슈 #23 |
| 12-26 | 업로드는 단일 PUT으로 하고 크기는 도착한 뒤에 확인한다 | 이 문서 "음원 업로드와 변환의 틀", 이슈 #23 |
| 12-26 | 화면의 검사는 서버의 검사와 별개인 1차 방어다. 화면이 올리기 전에 먼저 막고, 서버가 같은 규칙을 다시 본다. 어느 한쪽이 다른 쪽을 대신하지 않는다 | 이 문서 "음원 업로드와 변환의 틀"의 화면의 1차 방어, 이슈 #23 |
| 12-26 | 미리듣기 구간의 반려 사유는 `PREVIEW_OUT_OF_RANGE`다. enum과 CHECK를 새 마이그레이션으로 같이 바꾼다 | 커밋 `a20192f` |
| 12-26 | PR #34, #38, #36, #33을 이 순서로 `dev`에 병합한다(PO 결정) | 병합 커밋 `f11fb22`, `6008327`, `d20d4b3`, `d45a371` |
| 12-26 | API 모델은 초안대로 병합한다. 쓰기의 결과는 Info, 조회의 결과는 View다. 패키지는 종류별로 나눈다. DTO는 domain의 enum을 직접 쓴다 | PR #36 |
| 12-26 | 장르 조회의 코드는 검토한 대로 넣는다. 저장소 구현은 `infrastructure.persistence`에 두고 쿼리는 JPQL로 적는다. 테스트는 컨트롤러에서 DB까지 잇는 것 하나다 | 이슈 #24, 커밋 `ad2f172` |
| 12-26 | 팀에 알릴 것과 팀이 함께 정할 것을 이슈로 올린다. 로그인 헤더와 리뷰 규칙은 정하지 않은 채로 둔다 | 이슈 #39 |
| 12-26 | 단계 2를 `dev`에 병합한다. 8082, 8080, `/swagger-ui.html`에서 직접 확인했다 | PR #40, 병합 커밋 `d3148dd` |
| 12-26 | 맡긴 초안은 저장소에 넣기 전에 코드를 먼저 보고, 검토가 끝난 뒤에 넣는다 | 이 문서 "진행 방식" |
| 12-26 | 단계 3은 조회, 등록, 수정의 세 조각으로 나눈다. 로그인이 필요 없는 조회를 먼저 한다 | 이 문서 "단계 3" |
| 12-26 | 음악 오류 코드의 이름은 초안의 다섯 개를 그대로 쓴다. `MUSIC_` 같은 접두사는 붙이지 않는다 | 이 문서 "단계 3", PR #42 |
| 12-26 | 로그인 헤더가 정해지기 전에는 임시 헤더로 요청한 창작자를 받아 등록과 수정을 먼저 만든다. 정해지면 거기에 맞춘다 | 이 문서 "단계 3", PR #42 |
| 12-26 | 창작자 확인은 포트를 두고 임시 구현으로 먼저 만든다. user-service의 API는 팀 회의에서 요청하고, 제공되면 그 API에 맞춘다 | 이 문서 "단계 3", 이슈 #39 |
| 12-26 | 임시 헤더의 이름은 `creatorId`다. `@RequestHeader UUID creatorId`처럼 매개변수 이름으로 묶는다 | 이 문서 "단계 3", PR #42 |
| 12-26 | 창작자가 아닌 요청의 오류 코드는 `CREATOR_REQUIRED`(403)다 | 이 문서 "단계 3", PR #42 |
| 12-26 | 요청한 사람을 알리는 헤더가 없으면 401로 답한다. 코드는 `LOGIN_REQUIRED`이고 `common`의 `CommonErrorCode`에 둔다 | 이 문서 "단계 3", PR #42 |
| 12-26 | 로그인 세션은 Redis에 두지 않는다(팀 회의 결정). 12-25의 "Redis 세션으로 확인한다"를 대신한다. content-service는 헤더만 읽고 세션 저장소에 붙지 않는다 | 팀 회의. 이 문서 "단계 3", PR #42. POL-25와 README는 아직 고치지 않았다 |
| 12-26 | 로그인 방식은 JWT가 유력하지만 정해지지 않았다. content-service는 바뀌는 것이 없어서 Redis로 적힌 문서를 고치는 일은 미룬다 | 이 문서 "팀과 정할 것" |
| 12-27 | 단계 3을 마무리한다. 조회, 등록, 수정을 함께 만들고 목 데이터를 쓰는 테스트, OpenAPI 문서, 문서 갱신까지 한다 | 이 문서 "단계 3", 이슈 #43, PR #44 |
| 12-27 | 단계 3의 초안은 그대로 간다 | 이 문서 "단계 3"의 "초안대로 넣은 것" |
| 12-27 | 기능을 만들 때 그 기능의 불변식을 함께 만들고 검증한다. 아티스트부터 그렇게 했다 | 이 문서 "단계 3"의 "불변식", PR #44 |
| 12-27 | 보이는 글자가 하나도 없는 활동명은 받지 않는다. 줄바꿈 없는 공백, 폭 없는 공백, 한글 채움 문자만으로 된 이름이다 | 이 문서 "단계 3"의 "보이는 글자", PR #44 |
| 12-27 | 다음 단계로 가기 전에 음악 domain의 상태가 애그리거트 루트로만 바뀌는지 점검한다. 애그리거트마다의 불변식은 이 점검에서 뺀다 | 이 문서 "애그리거트 경계 점검", PR #44 |
| 12-27 | 모든 코드는 보고와 검토를 거친 뒤에 저장소에 넣는다. 팩토리, 행위 메서드, 불변식도 같다 | 이 문서 "진행 방식" |
| 12-27 | 기능마다 중점 목표를 먼저 정하고, 판단과 이유를 남긴다 | 이 문서 "중점 목표", "판단 기록" |
| 12-27 | 단계 4의 중점 목표는 가격의 정확성이다. 동시 변경은 그 검증으로 쓴다 | 이 문서 "중점 목표", "단계 4" |
| 12-27 | 트랙 가격은 100원 이상 100만 원 이하이고 1원 단위다. 상한은 초기값이다(MP-03) | 이 문서 "단계 4" |
| 12-27 | 지금과 같은 금액(같은 정책 버전)을 다시 보내면 새 가격 버전을 만들지 않고 현재 버전을 돌려준다 | 이 문서 "단계 4" |
| 12-27 | 가격 버전을 고치거나 지우는 것과 다른 트랙의 가격을 가리키는 것을 DB에서도 막는다. 트리거와 복합 외래 키다 | 이 문서 "단계 4"의 "마이그레이션" |
| 12-27 | 트랙 수정에서 빈 문자열은 값을 지운다. ISRC, 언어, 장르, 가사다. null은 "바꾸지 않음" 그대로다 | 이 문서 "단계 4" |
| 12-27 | 가격의 시행 시각은 요청에서 받지 않고 처리한 시각으로 둔다. 가격 정책 버전은 포트를 두고 임시 구현이 준다. 겹친 수정은 409로 알리고 `revision`은 받지 않는다. 제목과 표기 이름에도 "보이는 글자" 규칙을 쓴다 | 이 문서 "단계 4" |
| 12-27 | 음원을 올리고 처리하는 동안에는 트랙 전체를 잠근다. 제목, 크레딧, 가격도 바꾸지 못한다 | 이 문서 "처리 중의 잠금" |
| 12-27 | NUL 문자가 든 문자열은 요청 검증에서 400 `VALIDATION_FAILED`로 거절한다. 12-28에 줄바꿈과 탭이 아닌 제어 문자 전체로 넓혔다 | 커밋 `4d989dd` |
| 12-27 | 요청의 모양은 DTO의 어노테이션과 `@Valid`로 적극적으로 막는다. 안에 든 요청 객체도 같다. 형식이 틀린 요청의 `code`는 `VALIDATION_FAILED` 하나로 모은다 | 커밋 `8e5346e` |
| 12-27 | 아티스트 소개는 1,000자까지 받고, 검색 색인에는 넣지 않는다 | 커밋 `8e5346e`, 이 문서 "판단 기록" |
| 12-27 | 새 테스트는 JUnit의 `Assertions`(`assertTrue`, `assertEquals` 등)로 쓰고, 값을 직접 넣는 단순한 모양으로 둔다 | 이 문서 "진행 방식" |
| 12-27 | 코드는 커밋하기 전에 먼저 보이고, 설명하고, 검토를 받은 뒤에 넣는다. 작은 수정도 같다 | 이 문서 "진행 방식" |
| 12-28 | 크레딧은 트랙 하나에 50개까지다 | 이 문서 "단계 4" |
| 12-28 | 가격의 규칙은 `Money`가 지킨다. `Money`의 생성자를 막아 `trackPrice`로만 만들고, `addPrice`는 `Money`를 받는다 | 이 문서 "판단 기록" |
| 12-28 | 가사는 선택으로 두고, 트랙에 연주곡 표시(`isInst`)를 더한다. 연주곡에 가사나 가사 언어가 있으면 400으로 거절한다 | 이 문서 "단계 4" |
| 12-28 | 공개된 트랙만 누구나 본다. 나머지 상태는 소유 창작자만 보고 다른 사람에게는 404다 | 이 문서 "단계 4" |
| 12-28 | 줄바꿈과 탭이 아닌 제어 문자는 400 `VALIDATION_FAILED`로 거절한다. 설계 문서의 "제거 후 저장"과 다르다. 몰래 지우면 보낸 값과 저장된 값이 달라진다 | 이슈 #54 |
| 12-28 | 작업은 이슈부터 만들고 그 이슈의 브랜치 안에서 한다. 앞선 PR이 열려 있으면 먼저 병합한다 | 이 문서 "작업 규칙" |
| 12-28 | `Money`와 통화는 각 도메인이 갖는다. `common`에는 금액의 자릿수와 자릿수를 맞추는 규칙(`Amounts`)만 둔다 | PR #60, #61, 이 문서 "판단 기록" |
| 12-28 | 단계 4를 `dev`에 병합한다 | PR #61, 병합 커밋 `98ffa29` |
| 12-28 | 첫 DB 트리거를 이슈와 커밋 메시지에 적어 `dev`에 남긴다. 팀이 AI 에이전트로 개발하므로 다른 에이전트도 알 수 있어야 한다 | `music/domain/package-info.java` |
| 12-28 | 음악은 단계 4에서 멈추고 소설 도메인을 먼저 만든다 | 이 문서 "이번 목표" |

## 판단 기록

무엇을 왜 그렇게 정했는지를 남긴다. "정한 것"은 날짜와 결정만 적는 목록이고, 여기에는 판단이 갈렸던 것만 골라 그때의 문제, 고른 것, 다른 안, 결과를 적는다. 결정은 음악 담당(PO)이 했다. 추천을 고른 것은 그렇게 적는다. 2026-12-27부터 기능마다 중점 목표와 그 이유도 여기에 남긴다.

| 날짜 | 판단 | 그때의 문제 | 고른 것 | 다른 안 | 결과와 검증 |
| --- | --- | --- | --- | --- | --- |
| 12-25 | 진행 순서 | domain 계층을 모두 끝낸 뒤 API로 가려 했다. 엔터티에 팩토리가 없어 쓰기 API를 만들 수 없고, 규칙이 실제 요청과 저장으로 확인되지 않은 채 쌓이며, 다른 서비스는 API 계약을 기다린다 | 기능 하나마다 팩토리·불변식부터 컨트롤러와 테스트까지 끝낸다 | domain을 먼저 모두 끝낸다 | 단계 1, 2를 기능 단위로 `dev`에 병합했고 단계 3이 PR #44에 있다 |
| 12-26 | 로그인이 정해지기 전의 쓰기 API | 요청한 사람을 알리는 헤더의 이름과 값의 뜻을 팀이 정하지 않았다. user-service에 창작자 확인 API가 없다. 기다리면 쓰기 API가 모두 멈춘다 | 임시 헤더(`creatorId`)로 받는다. 창작자 확인은 포트를 두고 임시 구현으로 만든다 | 로그인이 정해질 때까지 기다린다 | 단계 3을 구현했다. 정해지면 바꿀 곳이 네 곳으로 정리돼 있다("단계 3"의 "나중에 바꿀 것") |
| 12-26 | 요청한 사람을 알 수 없는 요청 | Spring의 기본은 헤더가 없으면 400이다 | 401 `LOGIN_REQUIRED`. 누가 요청했는지 모르는 것은 입력 오류가 아니라 로그인이 안 된 것이다. 음악만의 오류가 아니어서 `common`에 둔다 | 400 그대로 둔다 | `creatorId` 헤더가 없으면 401인 것이 테스트에 있다. 다른 헤더가 없을 때는 400 그대로인 것을 시험 서버에서 확인했다 |
| 12-27 | 오류 코드를 두는 곳 | 오류 코드가 `common`, content 공통, 음악의 세 곳에 놓일 수 있다 | 그 뜻을 함께 쓰는 범위 가운데 가장 좁은 곳(추천을 골랐다) | `CREATOR_REQUIRED`도 음악에 둔다(처음 적은 안) | `LOGIN_REQUIRED`는 `common`, `CREATOR_REQUIRED`는 content 공통, 나머지는 음악에 있다 |
| 12-27 | 불변식을 만드는 때 | 단계 3의 초안은 API와 그 테스트까지였다. 불변식을 하나씩 세워 지키는 곳과 빠진 곳을 따져 본 적이 없었다 | 기능을 만들 때 그 기능의 불변식을 함께 만들고 검증한다. 지키는 곳을 요청 검증, application, domain, DB로 겹쳐 두고 불변식마다 위반을 거부하는 테스트를 붙인다 | 없음 | 수정 API가 전각 공백뿐인 활동명에 500을 내던 것, 등록과 수정이 줄바꿈이 든 활동명을 다르게 다루던 것을 찾아 고쳤다. 규칙을 일부러 깬 31가지를 테스트가 모두 잡았다 |
| 12-27 | 보이지 않는 글자뿐인 활동명 | 검증하다가 줄바꿈 없는 공백(U+00A0)이나 폭 없는 공백(U+200B)만 보내도 등록되는 것을 확인했다 | 받지 않는다. 화면에 보이는 글자가 하나는 있어야 한다 | 지금대로 받는다 | 보이지 않는 글자뿐인 이름 열 가지가 등록과 수정에서 모두 400이다. 한글 채움 문자(U+3164)도 막았다. JDK가 모르는 새 이모지 하나짜리 이름은 거절되는 한계가 있다 |
| 12-27 | 업무 규칙을 넣기 전의 점검 | 트랙부터 업무 규칙이 본격적으로 들어간다. 상태를 애그리거트 밖에서 바꿀 수 있는지 확인한 적이 없었다 | 다음 단계로 가기 전에 상태가 애그리거트 루트로만 바뀌는지 음악 domain 전체를 점검하고 테스트로 남긴다 | 없음 | 아홉 가지를 봤고 목록과 배열을 그대로 내주던 여섯 곳을 막았다. `MusicAggregateBoundaryTest`가 경계를 여는 변경 20가지를 모두 잡는다 |
| 12-27 | 코드를 넣는 순서 | 단계 3은 마무리를 먼저 하고 PR에서 검토했다. 단계 4부터는 업무 규칙과 불변식이 본격적으로 들어간다 | 모든 코드는 보고와 검토를 거친 뒤에 넣는다. 기능마다 중점 목표를 먼저 정한다 | 단계 3처럼 넣은 뒤에 검토한다 | 단계 4는 설계 보고부터 시작한다 |
| 12-27 | 단계 4의 중점 목표 | 가격, 동시 변경, 소유, 게시 상태 가운데 무엇을 깊게 할지 정해야 했다 | 가격의 정확성(추천을 골랐다). 주문과 정산이 그대로 가져갈 금액이 여기서 처음 생긴다 | 동시 변경, 소유와 권리, 게시 상태를 앞에 둔다 | 지금 스키마는 다른 트랙의 가격을 현재 가격으로 가리켜도 받고 가격 버전을 SQL로 고치거나 지울 수 있다는 것을 시험으로 확인했다. 복합 외래 키와 트리거를 넣으면 모두 거부된다 |
| 12-27 | 트랙 가격의 상한 | 기본안은 "상한 없음"이었다. 시험하니 10경 원부터 DB가 거부해 500이 되고, `1e10000000` 같은 짧은 요청의 계산에 3.8초가 걸렸다 | 100만 원을 초기값으로 둔다(추천을 골랐다). 상한을 자릿수 맞추기보다 먼저 검사한다 | 상한 없이 간다 | 검사 순서를 바꾸면 같은 요청을 1밀리초 안에 거부한다 |
| 12-27 | 음원 처리 중의 잠금 | 처리 중에 트랙을 바꾸면 무엇이 확정된 것인지 알기 어렵다. 올리자마자 바로 들을 수 있어야 하는 것은 아니다 | 트랙 전체를 잠근다(직접 정했다). 바로 들을 수 있어야 하는 것이 아니므로 처리 중에는 확실히 막는다 | 음원에 걸린 일만 막고 제목과 가격은 바꾸게 둔다(추천했던 안) | 상태를 보고 막는 것만으로는 틈이 남는 것을 시험으로 확인했다. 업로드 시작이 트랙의 `revision`을 올리고, 바꾸는 요청이 트랙을 먼저 읽어야 막힌다. 대신 처리가 끝나지 않으면 제목도 고칠 수 없으므로 잠금을 푸는 길을 함께 만들어야 한다 |
| 12-27 | 아티스트 소개의 길이와 검색 | 소개의 길이에 끝이 없었다. 소개를 Elasticsearch로 색인할 생각이었는데, 길이가 부담이 되는지와 색인하는 것이 맞는지 따져야 했다 | 1,000자까지 받고 색인에는 넣지 않는다(추천을 골랐다). 소개에 다른 가수의 이름을 적으면 그 이름의 검색에 나오고, 일부러 적는 일도 생긴다 | 소개도 색인한다. 더 짧게 받는다 | 1,001자는 등록과 수정에서 400이다. 원본이 PostgreSQL에 있어 필요해지면 나중에 색인할 수 있다 |
| 12-28 | 가격 규칙을 검사하는 곳 | `Money`의 생성자가 공개라 규칙을 거치지 않은 `new Money(5원)`을 만들 수 있었다. `addPrice`가 그것을 받으면 규칙을 지나친다 | `Money`가 스스로 지킨다(직접 제안했다). 생성자를 막아 규칙에 맞는 `Money`만 있을 수 있다 | `addPrice`가 금액(`BigDecimal`)을 받아 안에서 검사한다(추천했던 안) | 가격 규칙을 하나씩 깬 변경을 테스트가 모두 잡았다. 정산처럼 규칙이 다른 금액이 필요해지면 타입을 나눈다 |
| 12-28 | 겹친 수정을 알아채는 곳 | `revision` 비교만 믿었는데, 같은 크레딧을 함께 더하면 유일 조건에 먼저 걸리고, 반대 순서로 더하면 교착 상태가 됐다. 둘 다 `revision`까지 가지 못해 500이 된다 | 저장소 어댑터가 세 경우를 모두 409 `TRACK_EDIT_CONFLICT`로 바꾼다 | 트랙을 읽을 때 행을 잠근다(비관적 잠금). 겹치는 일이 드문데 모든 수정이 줄을 선다 | 한 트랙에 다섯 요청을 동시에 580번 보냈다. 성공한 수와 `revision`이 같고 나머지는 모두 409였다(PostgreSQL 16) |
| 12-28 | 가사가 없는 트랙 | 가사는 선택 항목이다. 비어 있으면 연주곡인지, 창작자가 아직 넣지 않은 것인지 알 수 없다 | 연주곡 표시를 따로 둔다(직접 제안했다). 연주곡에 가사나 가사 언어가 있으면 거절한다. 어느 쪽이 맞는지 서버가 고르지 않는다 | 표시를 두지 않는다. 연주곡으로 바꾸면 가사를 지운다 | domain과 DB CHECK가 함께 막는다. 가사가 있는 트랙에 연주곡 표시만 보내면 400이고 트랙은 바뀌지 않는다 |
| 12-28 | 제어 문자 | NUL 문자만 막고 백스페이스 같은 나머지는 그대로 저장했다. 설계 문서는 "제거 후 저장"이다 | 줄바꿈과 탭만 받고 나머지는 거절한다(추천을 골랐다) | 설계 문서대로 지운 뒤 저장한다. 그대로 받는다 | 지우면 보낸 값과 저장된 값이 조용히 달라진다. 유니코드 글자를 모두 넣어 봐서 거절되는 것이 62개뿐인 것을 확인했다. 아티스트의 활동명과 소개에도 함께 걸린다 |
| 12-28 | 금액 타입을 두는 곳 | 정산과 음악이 같은 자릿수 규칙을 따로 갖고 있었다. `common`으로 옮길 때 `Money`까지 옮길지 정해야 했다 | 자릿수 규칙(`Amounts`)만 `common`에 두고 `Money`는 각 도메인에 둔다(직접 정했다) | `Money` 클래스도 `common`으로 옮긴다 | 트랙 가격의 범위와 1원 단위는 음악의 규칙이라 다른 서비스가 바꿀 일이 없다. 자릿수는 한곳에서 바뀐다. 옮긴 뒤에도 가격 테스트가 그대로 통과했다 |

2026-12-25 이전의 판단(식별자를 객체를 만들 때 넣기, 금액 타입, enum 컬럼, 테이블 생성 방식, 오류 응답의 형식)은 "정한 것"과 그때의 이슈·PR에 이유가 있다. 필요하면 여기로 옮긴다.

## 지나온 일

- PR #5를 리뷰어 승인 없이 병합했다가 PR #7로 되돌렸고, 같은 변경을 PR #8로 다시 올렸다.
- PR #8은 2026-12-24에, PR #13과 #16은 2026-12-25에 리뷰어 승인 없이 병합했다(PO 결정). 병합 커밋은 `3b84181`, `f8edb17`, `6d6c779`다.
- 이 문서는 2026-12-25까지 `contents/feature/6-music-invariants` 브랜치에만 있었다. domain을 먼저 끝내는 계획이었고, 같은 날 기능 단위 계획으로 다시 썼다.
- 2026-12-25 밤에 브랜치 흐름이 `dev` 기준으로 바뀌었다(#29, PR #30). 그때 `main`으로 열려 있던 PR #17, #18, #22, #26의 병합 대상을 `dev`로 바꿔 병합 커밋으로 합쳤다. 리뷰어 승인은 없었다(PO 결정). 정산 PR #19, #28은 담당자가 먼저 `dev`에 병합했다.

## 작업 규칙

- **브랜치**: 최신 `dev`에서 작업 브랜치를 만들고 PR은 `dev`로 올린다(2026-12-25, CONTRIBUTING). `dev`와 `main`에는 직접 푸시하지 않는다.
- **리뷰어**: 강사 리뷰는 `dev` → `main` PR에서만 받는다. `dev`로 가는 PR은 CONTRIBUTING에 "리뷰어 1명 이상의 승인 뒤 병합"으로 남아 있고, 이 규칙을 어떻게 할지는 "정할 것"에 있다. 2026-12-23부터 `main`으로 가는 PR마다 리뷰어 upswp를 지정했지만 승인 없이 병합했다.
- **단위**: 이슈 하나를 브랜치 하나, PR 하나로 처리한다. 음악 엔터티의 하위 이슈는 #3 아래에, 기본 API의 하위 이슈는 #14 아래에, 음악 기능의 하위 이슈는 #23 아래에 둔다.
- **역할**: 무엇을 만들지와 규칙, 중점 목표는 직접 정한다. 코드는 초안을 맡기고, 보고와 검토를 거친 뒤에 저장소에 넣는다(2026-12-27부터. "진행 방식"). 팩토리, 행위 메서드, 불변식 검증도 같다. 2026-12-27 전에는 이 부분을 직접 작성하고 ERD를 엔터티·enum·값 객체 필드로 옮기는 구조 매핑만 맡기기로 했었다.
- **앞 작업 위에서 이어 갈 때**: 앞 작업이 아직 `dev`에 병합되지 않았으면 다음 작업 브랜치를 앞 작업 브랜치에서 만든다. PR은 앞 PR이 병합된 뒤에 올리고, 올리기 전에 `git merge origin/dev`로 맞춘다. 푸시한 브랜치는 rebase하지 않는다.
- **검증**: `./gradlew build --offline`, 단위 테스트, 구조를 바꿨으면 DDL 대조. PR과 `dev`·`main` 푸시에서 CI가 빌드한다.
- **기록**: 결정과 이유는 이슈나 커밋 메시지에 상세히 남긴다(2026-12-25).

## 팩토리와 저장에서 지킬 규칙

식별자를 객체를 만들 때 넣기로 하면서(2026-12-24) 정한 규칙이다.

- 팩토리와 내부 엔터티의 생성자에서 `UuidV7.generate()`로 채운다. 넣지 않고 저장하면 `IdentifierGenerationException`이 난다.
- 저장소로 직접 저장하는 루트 7개는 `AssignedIdEntity`를 상속한다. Spring Data `save()`가 `isNew()`를 보고 `persist`로 간다. 상속하지 않으면 ID가 있는 새 객체를 `merge`해서 SELECT가 먼저 나가고 복사본이 관리된다.
- 읽어 온 엔터티에 자식을 추가한 뒤에는 `save()`를 다시 부르지 않는다. 다시 부르면 새 자식마다 SELECT가 나가고 복사본이 관리된다.
- `addPrice`는 새 가격 버전을 목록에 넣고 `currentPriceVersionId`를 같은 메서드에서 바꾼다. 새 트랙과 첫 가격 버전을 한 트랜잭션에서 만들 때는 저장한 뒤에 가리킨다. ERD의 `current_price_version_id` FK가 즉시 검사라서, 가리킨 채로 저장하면 FK 위반이 난다.
- 복합 키 엔터티(`MusicPlaybackEligibility`, `MusicReleaseTrack`)와 `MusicGenre`는 UUID를 만들지 않는다.

## 애그리거트별 불변식 목록

기능을 만들 때 해당 애그리거트의 목록을 가져다 쓴다. 팩토리, 행위 메서드, 불변식은 직접 작성하고, 불변식마다 위반 입력을 거부하는 단위 테스트를 둔다.

의존 방향은 이렇다. Track은 음원 버전을 가리키고, 발매 검사는 음원 버전을 읽고, 재생 허가는 트랙과 음원 버전을 읽는다.

### Genre·Artist·Track

길이 같은 자세한 조건은 음악 API 상위 이슈의 본문에 있다(이슈 #6에서 옮겼다).

- [x] ID를 어디서 만들지 정한다(만들 때 넣는다)
- [ ] 장르: `register`, `rename`, `reorder`, `deactivate`, `activate`
- [x] Artist: `create`, `rename`, `updateProfile`, `changeGenres`. 초안대로 가기로 했고 불변식을 보강해 검증했다(2026-12-27). 표는 "단계 3"의 "불변식"에 있다
- [x] 장르 코드(`MusicGenreCode`)의 형식 위반을 오류 코드로 알린다(2026-12-27)
- [x] Track: `create`, `updateInfo`, `replaceCredits`, `addPrice`(2026-12-28). 표는 "단계 4"의 "결과"에 있다
- [ ] Track: `hide`, `unhide`, `takeDown`, `restore`, 상태 불변식. 발매 단계에서 한다
- [x] 컬렉션을 읽기 전용으로 내준다. Artist의 `genres`, Track의 `credits`와 `priceVersions`, AudioVersion의 `renditions`와 `rightsDeclarations`, Release의 `tracks`. `Fingerprint`의 배열은 복사해서 내준다(2026-12-27, "애그리거트 경계 점검")

만들 때 살필 점:

- `replaceCredits`: Hibernate는 flush할 때 INSERT를 DELETE보다 먼저 내보낸다. 크레딧을 지우고 같은 `(role, displayName)`으로 다시 넣으면 유니크 제약에 걸린다. 그래서 남길 것은 남기고 바뀐 것만 넣고 뺀다.
- 컬렉션과 배열 필드를 더하면 getter를 직접 써서 읽기 전용이나 복사본으로 내준다. 클래스의 `@Getter`가 만드는 getter는 안의 것을 그대로 내준다. 빠뜨리면 `MusicAggregateBoundaryTest`가 잡는다.
- 팩토리와 내부 엔터티의 생성자는 `id`부터 채운다.

### AudioVersion

설계 원고 5.4, 상태 전이는 `음악_기능_및_흐름_정의` 6.1.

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
- `startValidation`과 `startTranscoding`은 이미 그 단계이거나 지나간 버전에서는 예외 없이 지나간다. `complete`와 `reject`는 정해진 상태가 아니면 예외다(2026-12-26, "음원 업로드와 변환의 틀"의 상태 전이).
- `isFinished`(`READY`, `REJECTED`, `FAILED`)가 필요하다. 끝난 버전에 늦게 온 결과를 application이 버릴 때 쓴다.
- 반려 사유 `PREVIEW_OUT_OF_RANGE`를 더했다(2026-12-26, 커밋 `a20192f`). enum과 CHECK를 같이 바꿨다.
- 재생본은 `cascade ALL`이고 `orphanRemoval`은 없다. `MusicAudioRendition`에는 `@Immutable`을 붙이지 않았다. 권리 확인만 `@Immutable`이다.

### Release

설계 원고 5.2, 상태 전이는 6.2.

- [x] 구조: `music_release`(16), `music_release_track`(4). `music_release_track`은 복합 PK `(release, disc, track_no)`다
- [x] enum `MusicReleaseType`, 값 객체 `TrackNumber`의 필드. 커버는 `StoredObject`를 다시 쓴다
- [ ] `TrackNumber`의 검증하는 생성자와 단위 테스트
- [ ] 트랙리스트: 번호는 디스크별 1부터 연속, 같은 트랙 중복 금지, 유형별 곡 수(MP-07), DRAFT·SCHEDULED에서만 편집
- [ ] 행위: `editTracklist`, `changeCover`, `schedule`, `cancelSchedule`, `publish`, `takeDown`, `restore`. SCHEDULED면 발매 일시가 있어야 한다

만들 때 살필 점:

- 수록곡의 키는 `MusicReleaseTrackId`(`releaseId` + `TrackNumber`)이고 `@MapsId`로 릴리스에 묶었다.
- 번호가 PK라서 순서를 바꾸면 행을 지우고 새로 넣게 된다. Hibernate가 INSERT를 먼저 내보내므로 같은 트랙을 다른 번호로 옮기면 유니크 `(release_id, track_id)`에 걸린다. `replaceCredits`와 같은 문제다.

### 재생 자격과 재생 허가

설계 원고 5.5, 5.6, 상태 전이는 6.3.

- [x] 구조: `music_playback_eligibility`(12), `music_playback_grant`(8). 재생 자격은 복합 PK `(user, track)`이다
- [x] enum 3개: `MusicEligibilityStatus`, `MusicEligibilitySource`, `MusicPlaybackScope`. 값 객체 `PlaybackResource`의 필드
- [ ] 재생 자격: `grant`, `issueFullPlayback`. 이벤트 순번이 마지막 반영값보다 작으면 무시, ACTIVE에서만 전곡 허가, 제공 개시는 한 번만 기록
- [ ] 재생 허가: 만료는 발급보다 뒤이고 발급 + 3시간 이하

만들 때 살필 점:

- 재생 자격의 키는 `MusicPlaybackEligibilityId`(`userId`, `trackId`)다. 키가 처음부터 채워져 있지만 `AssignedIdEntity`를 상속해서 `save()`가 `persist`로 간다.
- `PlaybackResource`는 설계 원고대로 `resource_path`와 `expires_at`을 묶었고 `issued_at`은 엔터티에 있다. "만료는 발급보다 뒤이고 발급 + 3시간 이하"는 값 객체 혼자서는 검사할 수 없으므로 재생 허가를 만드는 쪽에 둔다.

환불에 걸린 `suspendForRefund`, `revoke`, `restore`는 넣지 않는다. 환불 규칙이 보류 상태다(BR-M10).

### 애그리거트 경계 점검

다음 단계로 가기 전에 음악 domain 전체에서 상태가 애그리거트 루트의 메서드로만 바뀌는지 점검했다(2026-12-27). 밖에서 바꿀 길이 열려 있는지만 봤고, 애그리거트마다의 불변식은 보지 않았다. 그것은 기능을 만들 때 그 애그리거트의 테스트가 본다.

애그리거트는 일곱이다. 루트만 저장소를 가진다.

| 루트 | 안의 엔터티 | 다른 애그리거트를 가리키는 방법 |
| --- | --- | --- |
| `MusicGenre` | 없음 | 없음 |
| `MusicArtist` | 없음. 장르 목록은 값(`MusicGenreCode`)이다 | 장르는 코드로 |
| `MusicTrack` | `MusicTrackCredit`, `MusicTrackPriceVersion` | 아티스트, 음원 버전은 식별자로 |
| `MusicAudioVersion` | `MusicAudioRendition`, `MusicRightsDeclaration` | 트랙은 식별자로 |
| `MusicRelease` | `MusicReleaseTrack` | 아티스트, 트랙은 식별자로 |
| `MusicPlaybackEligibility` | 없음 | 트랙은 식별자로 |
| `MusicPlaybackGrant` | 없음 | 트랙, 음원 버전은 식별자로 |

점검한 것과 결과:

| 점검 | 결과 |
| --- | --- |
| 모든 엔터티가 애그리거트 하나에만 속한다 | 지켜지고 있었다. 엔터티 12개 |
| 엔터티와 값 객체에 공개 필드와 setter가 없다 | 지켜지고 있었다 |
| 루트에 공개 생성자가 없다. 팩토리로만 만든다 | 지켜지고 있었다 |
| 자식 엔터티를 밖에서 만들거나 고칠 수 없다. 공개 생성자, 공개 팩토리, 값을 받는 공개 메서드가 없다 | 지켜지고 있었다 |
| 값 객체는 바뀌지 않는다. 반환값이 없는 공개 메서드가 없다 | 지켜지고 있었다 |
| 컬렉션은 읽기 전용으로, 배열은 복사해서 내준다 | **여섯 곳이 열려 있었다.** 아래에 있다 |
| 다른 애그리거트는 식별자로만 가리킨다 | 지켜지고 있었다. 엔터티를 객체로 가리키는 것은 루트와 그 자식 사이뿐이다. 자식이 자기 루트를 가리키는 다섯 곳과 루트의 자식 목록 다섯 개다 |
| 자식 엔터티는 루트의 목록으로만 저장된다 | 지켜지고 있었다. 루트의 목록이 저장을 자식에게 전파한다 |
| 저장소는 루트에만 있다 | 지켜지고 있었다. Spring Data 저장소는 `MusicArtist`, `MusicGenre`의 둘뿐이다 |

열려 있던 여섯 곳. 클래스의 `@Getter`가 안의 목록과 배열을 그대로 내줬다. 밖에서 자식 엔터티를 새로 만들 수는 없어도 목록에서 빼거나 비울 수는 있었다. `credits`와 `tracks`는 목록에서 빠진 것을 DB에서도 지우게 되어 있어서(orphanRemoval) 루트의 메서드를 거치지 않고 지워질 수 있는 자리였다.

| 곳 | 고친 것 |
| --- | --- |
| `MusicTrack.getCredits()`, `getPriceVersions()` | 읽기 전용으로 내준다 |
| `MusicAudioVersion.getRenditions()`, `getRightsDeclarations()` | 읽기 전용으로 내준다 |
| `MusicRelease.getTracks()` | 읽기 전용으로 내준다 |
| `Fingerprint.getValues()` | 배열을 복사해서 내준다 |

매핑은 바꾸지 않았다. Hibernate는 필드로 읽고 쓰므로 getter를 바꿔도 테이블과 컬럼은 그대로다.

점검은 `MusicAggregateBoundaryTest`로 남겼다. 클래스의 모양을 리플렉션으로 보는 단위 테스트라 DB도 Docker도 필요 없다. 위의 아홉 가지를 테스트 아홉 개가 본다. 경계를 여는 변경 20가지를 일부러 넣어 봤고 모두 테스트가 실패했다. 자식 엔터티의 setter와 공개 생성자, 루트의 공개 생성자, 값 객체의 변경 메서드, 목록과 배열을 그대로 내주기, 트랙이 아티스트를 객체로 가리키기, 자식 엔터티의 저장소, 목록에 없는 새 엔터티 같은 것이다.

앞으로 엔터티를 만들 때 지킬 것:

- 새 엔터티는 테스트의 애그리거트 목록(`AGGREGATES`)에 넣는다. 넣지 않으면 테스트가 실패한다.
- 자식 엔터티의 생성자와 변경 메서드에는 `public`을 붙이지 않는다. 같은 패키지의 루트만 부른다.
- 다른 애그리거트는 식별자(UUID, 코드)로 가리킨다.
- 자식 엔터티의 저장소를 만들지 않는다. 루트를 읽어서 루트의 메서드로 바꾼다.

이 점검이 보지 못하는 것:

- 메서드 안의 코드. 다른 계층이 리플렉션으로 필드를 바꾸거나 JPQL·SQL의 UPDATE로 DB를 직접 바꾸면 잡지 못한다. 지금 본 코드에는 그런 곳이 없다. 저장소의 `@Query`는 조회 둘뿐이고, 루트의 변경 메서드를 부르는 곳은 `MusicArtistCommandService`뿐이다(2026-12-27에 소스를 검색해 확인했다).
- 같은 `domain` 패키지 안에서의 호출. 자식 엔터티의 변경 메서드에 `public`을 붙이지 않아도 같은 패키지의 다른 애그리거트는 부를 수 있다. Java의 접근 제한으로는 더 좁힐 수 없어서 규칙으로 둔다.
- presentation은 지금 domain의 enum만 가져다 쓴다(확인했다). 이것은 테스트로 남기지 않았다.

### 애그리거트를 잇는 규칙

앞 단계의 엔터티가 모두 있어야 한다.

- [ ] `Track.switchAudioVersion(version)`: 같은 트랙의 READY 버전만 받는다
- [ ] `Track.publishWith(release)`와 DRAFT·SCHEDULED에서 나가는 상태 전이
- [ ] `ReleasePublishingPolicy`: 발매 조건(BR-M02)
- [ ] `OwnerCheckPolicy`: 창작자 확인 재생(BR-M19)
- [ ] `AdminReviewPolicy`: 관리자 검토 재생(BR-M21)

### 도메인 이벤트 타입

- [ ] 이벤트 타입만 정의한다: Track 5개, Release 1개, AudioVersion 2개, 재생 자격 2개

발행은 outbox가 있어야 하므로 domain 밖의 일이다.

## 규모

| 묶음 | 테이블 | 컬럼 | enum | 값 객체 | 구조 |
| --- | --- | --- | --- | --- | --- |
| Genre·Artist·Track | 6 | 45 | 4 | 3 | `main`에 있다(PR #8) |
| AudioVersion | 3 | 55 | 5 | 5 | `main`에 있다(PR #13) |
| Release | 2 | 20 | 1 | 1 | `main`에 있다(PR #13) |
| 재생 자격·허가 | 2 | 20 | 3 | 1 | `main`에 있다(PR #13) |

2026-12-24에 엔터티 12개에서 PostgreSQL DDL을 뽑아 `erd/services/content-service.dbml`과 대조했다. 13개 테이블 140개 컬럼의 이름과 NULL 여부, PK와 유니크의 컬럼 구성이 `music_artist_genre`만 빼고 일치한다. 타입과 PK 컬럼 순서의 차이는 "테이블 생성 방식"에 적었다. `price_amount`는 같은 날 엔터티와 ERD를 모두 `numeric(19,2)`로 바꿨다.

## 구조를 옮길 때의 기준

- 값 객체는 `@Embeddable`에 검증하는 생성자를 둔다: `Isrc.java`, `MusicGenreCode.java`, `Money.java`
- 식별자는 UUID v7이고 만들 때 `common`의 `UuidV7.generate()`로 넣는다. 저장소로 직접 저장하는 루트는 `AssignedIdEntity`를 상속한다. 다른 애그리거트와 다른 서비스는 ID로만 참조한다: `MusicArtist.java`, `MusicTrack.java`
- 금액은 `BigDecimal`이고 컬럼은 `numeric(19,2)`다. 자릿수 상수와 소수 자릿수를 2로 맞추는 규칙은 `common`의 `Amounts`에 있고 `Money`가 그것을 쓴다: `Amounts.java`, `Money.java`
- enum은 `@Enumerated(EnumType.STRING)`으로 두고 DB에서는 `varchar(255)`와 CHECK다. PostgreSQL enum 타입은 쓰지 않는다. 값의 기준은 Java enum이다(2026-12-25): `MusicPublicationStatus.java`
- 내부 엔터티는 `@ManyToOne(fetch = LAZY)`와 `mappedBy`로 잇는다. 지우는 것까지 전파할지는 ERD의 `[delete: cascade]`를 따른다
- nullable은 `erd/services/content-service.dbml`로 확인한다. `erd/09-music.dbml`에 잘못 붙어 있던 `not null` 12곳은 2026-12-24에 되돌렸다. 이 파일에서 다른 서비스의 테이블은 관계 컬럼만 둔 stub이므로 nullable은 소유 서비스의 DBML에서 본다
- DDL은 DB 없이 뽑을 수 있다. Hibernate `SchemaManagementToolCoordinator`에 PostgreSQL dialect와 `hibernate.boot.allow_jdbc_metadata_access=false`를 준다
- 복합 키는 `@EmbeddedId`로 두고 키 클래스는 `Serializable`과 `@EqualsAndHashCode`를 갖는다: `MusicReleaseTrackId.java`, `MusicPlaybackEligibilityId.java`. Jakarta Persistence 3.2부터 `Serializable`은 필수가 아니고 `equals`·`hashCode`는 필수다
- 같은 값 객체를 컬럼 이름만 바꿔 다시 쓸 때는 `@AttributeOverride`를 쓴다: `MusicRelease.cover`, `MusicAudioVersion.source`
- 고치지 않는 기록에는 `@Immutable`을 붙인다: `MusicTrackPriceVersion.java`, `MusicRightsDeclaration.java`, `MusicPlaybackGrant.java`

## 메모

단계를 진행하면서 참고할 것을 모았다.

- **테이블 생성 방식**: 정했다(2026-12-25, #20). Flyway로 SQL 파일을 적용하고 JPA는 `ddl-auto: validate`로 둔다. 파일 이름은 `V<YYYYMMDD>_<순번>__<도메인>_<설명>.sql`이고, `validate`는 `config-repo/content-service.yml`에만 켠다. 구현은 PR #34에 있다. 기준 SQL에서 제약과 인덱스에 이름을 붙였고(`pk_`, `uq_`, `ck_`, `fk_`, `ix_`), `music_artist_genre`는 PK 대신 유니크로 두었고, 재생 허가의 월 단위 파티션은 넣지 않았다. enum 컬럼은 `varchar(255)`와 CHECK로 둔다(2026-12-25). 값의 기준은 Java enum이고 엔터티(`@Enumerated(EnumType.STRING)` 14곳)는 그대로다. ERD의 음악 enum 컬럼 14개를 이 모양으로 바꿨고 DDL 초안에서 음악 enum의 `CREATE TYPE`이 빠졌다. 기준 SQL의 CHECK 목록이 Java enum과 같은지는 매핑 테스트(`MusicSchemaMigrationTest`)가 비교한다. DDL 초안의 FK는 `DEFERRABLE INITIALLY IMMEDIATE`다. 2026-12-24 DDL 대조에서 나온 차이는 이렇게 됐다. 길이 없던 `varchar` 9개(객체 키와 경로)는 엔터티에 맞춰 `varchar(255)`로 했다. 복합 PK의 컬럼 순서는 ERD대로 두었다(`music_release_track`은 `release_id, disc_no, track_no`, `music_playback_eligibility`는 `user_id, track_id`). 엔터티에서 뽑은 DDL과는 순서가 다르고, 이 상태로 `validate`가 통과한다. 금액 자릿수 `numeric(19,2)`는 2026-12-25에 모든 서비스 공통으로 확정했다. `current_price_version_id` FK는 `DEFERRABLE INITIALLY IMMEDIATE`로 두었다.
- **DB 매핑 테스트**: 2026-12-24에 PostgreSQL 16에서 손으로 돌려, 루트 7개의 `save()`가 SELECT 없이 INSERT만 내보내는 것과 cascade INSERT, 낙관적 잠금 증가를 확인했다. 스키마를 보는 `MusicSchemaMigrationTest`는 PR #34에 있다. 저장·조회를 보는 테스트는 저장소를 만들 때 함께 넣는다. 아티스트와 트랙은 넣었고(PR #44, #61) 나머지 루트는 아직이다. 테스트용 DB는 Testcontainers의 PostgreSQL로 정했다(2026-12-25, #20).
- **저장소, application, API**: 활성 장르 코드 확인(BR-M22), 활동명 중복, 소유자 일치처럼 조회가 필요한 검증이 여기에 온다. API 초안은 `음악_기능_및_흐름_정의` 3장에 있다. OpenAPI 문서(springdoc 3.3.0, `/swagger-ui.html`)는 PR #16으로 들어갔다. 공통 오류 응답은 PR #22로 `dev`에 들어갔다.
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
- 공통 오류 응답: `common/src/main/java/com/subart/common`, 이슈 #21, PR #22(`dev`에 병합)
- 테이블 생성 방식: 이슈 #20, PR #34, 마이그레이션 `content-service/src/main/resources/db/migration/`, DDL 초안 `../docs/versions/v1.17/config-docs/ERD/02_content-service/content-service.postgres.sql`
