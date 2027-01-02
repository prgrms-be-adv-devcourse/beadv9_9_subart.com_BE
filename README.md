# beadv9_9_subart.com_BE
프로그래머스 백엔드 단기심화 9기 subart.com 백엔드 레파지토리입니다.

## 기술 스택

Java 21 · Spring Boot 4.2.0 · Spring Cloud 2026.0.0 (Gateway · Config · Netflix Eureka) · Spring Data JPA · PostgreSQL 17 · Gradle 9.9.3 멀티 모듈

## 처음 시작하기

1. 저장소를 받는다. 이미 받았다면 `git switch dev`와 `git pull`로 최신 상태로 맞춘다.
2. `java -version`으로 JDK 21이 설치돼 있는지 확인한다.
3. `./gradlew build`로 전체 빌드가 되는지 확인한다. content-service의 테스트가 PostgreSQL 컨테이너를 띄우므로 Docker가 실행 중이어야 한다. 처음에는 Gradle과 라이브러리를 내려받느라 몇 분 걸린다.
4. IntelliJ에서는 저장소 루트 폴더를 연다. Gradle 프로젝트로 인식돼 11개 모듈이 함께 열린다.
5. 아래 [로컬 실행](#로컬-실행) 순서대로 서버를 띄우고 확인한다.
6. 맡은 서비스의 `domain/package-info.java`에서 그 서비스가 소유한 테이블을 확인한다.
7. [CONTRIBUTING.md](CONTRIBUTING.md)의 작업 흐름대로 이슈를 만들고 브랜치를 따서 작업을 시작한다.

## 모듈 구성

| 인프라 서버 | 포트 | 역할 |
| --- | --- | --- |
| `eureka-server` | 8761 | 서비스 명부. 각 서비스가 시작할 때 자기 주소를 등록하고, 게이트웨이는 이 명부를 보고 서비스를 찾는다. |
| `config-server` | 8888 | 설정 창고. 서비스들의 설정 파일(`config-repo/`)을 한곳에 모아 두고 서비스가 시작할 때 나눠 준다. |
| `gateway-server` | 8080 | 단일 입구. 바깥에서 오는 요청을 받아 경로에 맞는 서비스로 넘긴다. |

| 도메인 서비스 | 포트 | DB | ERD v1.16 설계 영역 | 소유 테이블 |
| --- | --- | --- | --- | --- |
| `user-service` | 8081 | `subart_user` | 01 계정과 권리 + 08 OAuth 인증 인프라 | users, creators, creator_follows, user_blocks, user_reports, user_report_actions, user_sanctions, oauth_accounts |
| `content-service` | 8082 | `subart_content` | 10 소설(v1.19), 09 음악(v1.17) | novel_genre, novel_tag, novel_series, novel_series_tag, novel_season, novel_unit, novel_unit_version, novel_reading_eligibility, novel_series_stat, novel_series_favorite, novel_comment, novel_comment_like, novel_series_review, novel_banner_placement, novel_change_history, content_report, content_report_action, music_genre, music_artist, music_artist_genre, music_release, music_release_track, music_track, music_track_credit, music_track_price_version, music_audio_version, music_audio_rendition, music_rights_declaration, music_playback_eligibility, music_playback_grant |
| `settlement-service` | 8084 | `subart_settlement` | 05 배분과 지급 | allocation, adjustment, payout_entry, payout_hold, payout_request, ad_revenue, monthly_settlement, monthly_settlement_item |
| `order-service` | 8085 | `subart_order` | 03 장바구니·주문·결제 | cart_item, orders, order_item, rental_entitlement, payment, refund, wallet, wallet_history, payment_history |
| `policy-service` | 8086 | `subart_policy` | 06 중 정책 버전·감사 기록 | policy_versions, audit_events |
| `consumption-service` | 8087 | `subart_consumption` | 04 감상 기록 | consumption_session, consumption_event, consumption_progress, bookmark |
| `notification-service` | 8088 | `subart_notification` | 07 알림 | notification_preferences, report_notifications |

`order-service`의 테이블은 ERD v1.16과 다르다. 주문·결제 설계안에 따라 장바구니 묶음(`carts`), 대여 조건 버전(`rental_term_versions`), 환불 항목(`refund_items`) 테이블을 두지 않고, 포인트는 충전 캐시와 함께 지갑(`wallet`, `wallet_history`)에서 관리한다. 대여 이용권(`rental_entitlement`)의 원본은 order-service가 갖고, content-service는 이벤트로 받은 사본(`novel_reading_eligibility`)으로 회차를 읽을 수 있는지 확인한다. 이용권 테이블은 지금 없고 대여 이벤트를 만드는 이슈에서 다시 만든다. 그 밖에 ERD v1.16의 테이블 가운데 `outbox_events`만 위 표에 없다. 업무 데이터와 같은 트랜잭션으로 저장해야 하므로 이벤트를 발행하는 서비스의 DB에 각각 둔다. `music_`으로 시작하는 13개는 ERD v1.17에서 추가한 음악 테이블이고, `novel_`로 시작하는 15개는 ERD v1.19에서 다시 정하고 v1.23에서 찜(`novel_series_favorite`)을 더한 소설 테이블이다. content-service의 음악과 소설은 `outbox_event`, `inbox_event`, `api_call_log`를 함께 쓴다.

### ERD 영역을 모듈로 옮긴 기준

- **OAuth(08)는 user-service 안에 둔다** (`com.subart.user.infrastructure.oauth`). 가입할 때 `users`와 `oauth_accounts`를 한 트랜잭션으로 저장해야 하고, 로그인 직후 회원 상태(ACTIVE)와 역할을 확인해야 해서 로그인은 계정 도메인과 늘 함께 움직인다. 서비스를 나누면 가입마다 분산 트랜잭션이 생기는데, 소유 테이블은 하나뿐이고 따로 배포·확장할 이유가 아직 없다. 설계 문서도 OAuth를 업무 도메인이 아닌 인증 인프라로 규정하므로 infrastructure 어댑터로 두고, 패키지 경계를 유지해 나중에 떼어 낼 수 있게 했다.
- **장바구니·주문·결제(03)는 order-service 하나에 둔다.** 주문과 결제는 서비스와 DB를 함께 쓰고 패키지로 나눈다. 장바구니·주문은 `com.subart.order`, 결제·환불·지갑은 `com.subart.payment`다. payment 패키지는 order 패키지의 테이블과 저장소를 직접 쓰지 않는다.
- **공통 기록(06)은 성격별로 나눴다.** 정책 버전·감사 기록은 policy-service, 발행 대기 이벤트는 각 서비스가 갖는다. 결제사 이벤트(`provider_events`)는 두지 않는다. 결제사 웹훅을 받지 않고 승인 응답과 조회로 결제를 확정하기 때문이다.
- **서비스 경계를 넘는 FK는 DB 제약 없이 식별자로만 참조한다.** 다른 서비스의 데이터는 그 서비스의 API로 얻는다.

> 03·06 영역의 테이블 배치는 구현 제안이다. 설계 문서 v1.16은 장바구니 소속을 미정으로 두고, 서버는 단일 애플리케이션의 모듈 경계부터 유지하는 안을 적고 있다. 팀에서 확정하면 이 표와 각 서비스의 `domain/package-info.java`를 함께 고친다.

## 4계층 구조

도메인 서비스는 모두 같은 구조다.

```
user-service/
├── build.gradle
└── src/main
    ├── java/com/subart/user
    │   ├── UserServiceApplication.java
    │   ├── presentation      # HTTP 요청·응답, DTO 변환, 입력 형식 검증
    │   ├── application       # 유스케이스 조율, 권한 확인, 트랜잭션·멱등 처리
    │   ├── domain            # 엔터티·VO, 업무 규칙·불변 조건·상태 전이
    │   └── infrastructure    # 저장소 구현, 외부 연동 어댑터
    │       └── oauth         # (user-service만) OAuth 인증 인프라
    └── resources/application.yml
```

| 계층 | 하는 일 | 두는 것 (예) |
| --- | --- | --- |
| `presentation` | 요청을 받아 형식을 검사하고 응답으로 바꾼다 | 컨트롤러, 요청·응답 DTO |
| `application` | 유스케이스의 순서를 조율한다. 권한 확인, 트랜잭션, 외부 호출 조정 | 유스케이스 서비스, 외부 연동 인터페이스 |
| `domain` | 업무 규칙과 상태 변화를 지킨다 | 엔터티, 값 객체(VO), 저장소 인터페이스 |
| `infrastructure` | DB와 외부 시스템에 실제로 접근한다 | 저장소 구현, 외부 API 클라이언트 |

- 의존 방향은 `presentation → application → domain`이다. 컨트롤러가 저장소를 직접 부르거나 도메인이 컨트롤러의 DTO를 알면 안 된다.
- `infrastructure`는 application·domain이 정의한 인터페이스를 구현한다. 인터페이스를 application과 domain 중 어디에 둘지는 쓰임에 따라 정한다.
- 계층별 책임과 서비스가 소유한 테이블은 각 패키지의 `package-info.java`에 적혀 있다.

## 로컬 실행

JDK 21과 Docker가 필요하다. 서비스는 시작할 때 config-server에서 설정을 받고 eureka-server에 자신을 등록하므로 이 둘을 먼저 띄운다. 명령마다 터미널을 하나씩 쓴다.

```bash
docker compose up -d                  # PostgreSQL 17(서비스별 DB를 자동으로 만든다)과 Kafka
./gradlew :eureka-server:bootRun      # :8761
./gradlew :config-server:bootRun      # :8888
./gradlew :gateway-server:bootRun     # :8080
./gradlew :user-service:bootRun       # :8081 — 필요한 서비스만 띄운다
```

잘 떴는지는 이렇게 확인한다.

| 확인할 것 | 방법 | 정상일 때 |
| --- | --- | --- |
| 서비스가 명부에 등록됐는가 | 브라우저에서 `http://localhost:8761` | 목록에 `USER-SERVICE` 등이 `UP`으로 보인다 |
| 설정이 배달되는가 | `curl http://localhost:8888/user-service/default` | 포트 8081과 DB 주소가 담긴 JSON이 나온다 |
| 서비스가 DB에 붙었는가 | `curl http://localhost:8081/actuator/health` | `"status":"UP"`이 나온다. DB가 꺼져 있으면 `DOWN`이다 |
| API 문서가 열리는가 | 브라우저에서 `http://localhost:8082/swagger-ui.html` | content-service의 API 목록에 `/health`가 보인다. JSON은 `/v3/api-docs`에서 받는다 |
| 게이트웨이가 요청을 넘기는가 | `curl -i http://localhost:8080/auth/oauth/google` | 아직 API가 없으므로 서비스가 404를 돌려준다 |

게이트웨이와 도메인 서비스는 config-server에 연결하지 못하면 `ConfigClientFailFastException`을 남기고 시작을 멈춘다. config-server가 뜬 뒤에 다시 실행한다. 이미 떠 있는 서비스는 config-server를 꺼도 계속 돈다.

서비스를 띄운 직후에는 게이트웨이가 명부를 받아 올 때까지 1분가량 503이 날 수 있다.

| 환경 변수 | 기본값 | 쓰는 곳 |
| --- | --- | --- |
| `CONFIG_SERVER_URL` | `http://localhost:8888` | 게이트웨이, 도메인 서비스 |
| `EUREKA_URL` | `http://localhost:8761/eureka` | 게이트웨이, 도메인 서비스 |
| `DB_HOST` | `localhost` | 도메인 서비스 |
| `DB_PORT` | `5432` | 도메인 서비스, docker compose |
| `DB_USERNAME` / `DB_PASSWORD` | `subart` / `subart` | 도메인 서비스, docker compose |
| `JWT_PRIVATE_KEY` | 없음 | user-service. 로그인 토큰(JWT) 서명용 RSA 개인키(PEM). 없으면 토큰 발급이 503이다 |
| `JWT_PUBLIC_KEY` | 없음 | 게이트웨이. 위 개인키의 공개키(PEM). 없으면 Bearer 토큰이 붙은 요청이 모두 401이다 |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | order-service |

로그인 토큰을 쓰려면 키를 만들어 두 서버를 실행하는 터미널에 넣는다. 키 파일은 커밋하지 않는다.

```bash
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out jwt-private.pem
openssl rsa -in jwt-private.pem -pubout -out jwt-public.pem
export JWT_PRIVATE_KEY="$(cat jwt-private.pem)"   # user-service를 띄우는 터미널
export JWT_PUBLIC_KEY="$(cat jwt-public.pem)"     # 게이트웨이를 띄우는 터미널
```

소셜 로그인이 생기기 전까지는 회원 번호만으로 토큰을 받는 임시 로그인을 쓴다. 비밀번호 없이 누구로든 로그인되므로 `local` 프로필에서만 켜진다.

```bash
SPRING_PROFILES_ACTIVE=local ./gradlew :user-service:bootRun
curl -X POST http://localhost:8080/auth/mock/login -H 'Content-Type: application/json' -d '{"memberId": 43}'
curl http://localhost:8080/users/me -H "Authorization: Bearer <받은 accessToken>"
```

5432 포트를 이미 쓰고 있다면 `DB_PORT=5433 docker compose up -d`로 띄우고, 서비스를 실행하는 터미널에도 같은 `DB_PORT`를 지정한다.

order-service는 Kafka가 꺼져 있어도 시작한다. 보내지 못한 이벤트는 `outbox_event`에 남았다가 Kafka가 켜지면 나간다. `docker compose down`으로 Kafka를 지웠다가 다시 띄웠다면 order-service도 다시 실행한다. 토픽을 order-service가 켜진 뒤 처음 보낼 때 한 번만 만들기 때문이다.

## 설정

각 모듈의 `application.yml`에는 이름과 Config Server 주소만 둔다. 나머지는 `config-server/src/main/resources/config-repo/`에서 관리한다.

| 파일 | 내용 |
| --- | --- |
| `application.yml` | 모든 서비스 공통 (Eureka 주소, actuator, JPA 기본값) |
| `gateway-server.yml` | 게이트웨이 포트와 라우트 |
| `<서비스 이름>.yml` | 서비스별 포트와 DB 접속 정보 |

설정을 고친 뒤에는 config-server와 그 설정을 받는 서비스를 다시 실행한다. 게이트웨이 라우트는 개발자용 계획서 v1.16 §5 "API 계약 초안"의 경로를 소유 서비스에 연결한 것이므로 API가 바뀌면 `gateway-server.yml`도 함께 고친다.

테스트는 config-server 없이 돈다. `@SpringBootTest`처럼 스프링을 띄우는 테스트가 있는 서비스는 `src/test/resources/application.yml`을 둔다. 테스트는 main의 `application.yml` 대신 이 파일을 읽는다. 테스트에는 `spring.cloud.config.enabled=false`도 적는다. 지금은 content-service, order-service, settlement-service에 있고, 다른 서비스는 그런 테스트를 처음 만들 때 더한다.

## DB 테이블

테이블은 엔터티가 아니라 마이그레이션 SQL 파일이 만든다. 서비스가 시작할 때 Flyway가 아직 적용하지 않은 파일을 버전 순서대로 실행하고, 그다음 JPA가 엔터티와 테이블이 맞는지 검사한다(`ddl-auto: validate`). 맞지 않으면 서비스가 뜨지 않는다.

지금은 content-service, settlement-service, order-service에 적용했다. 아래 표는 content-service의 예다.

| 항목 | content-service |
| --- | --- |
| 파일 위치 | `content-service/src/main/resources/db/migration/` |
| 파일 이름 | `V<YYYYMMDD>_<순번>__<도메인>_<설명>.sql`. 설명 앞은 밑줄 두 개다. 예: `V20261225_1__music_baseline.sql` |
| 설정 | `config-repo/content-service.yml`의 `spring.jpa.hibernate.ddl-auto: validate`, `spring.flyway.validate-migration-naming: true` |
| 적용 기록 | DB의 `flyway_schema_history` 테이블 |

테이블을 바꿀 때 지킬 것:

- 적용된 파일은 고치지 않는다. 바꿀 것은 새 파일로 더한다. Flyway는 적용한 파일의 체크섬을 기록해 두고 시작할 때마다 비교하며, 다르면 서비스가 뜨지 않는다.
- 엔터티를 바꾸면 같은 PR에 마이그레이션 파일을 넣는다. 빠뜨리면 validate에 걸려 서비스가 뜨지 않는다.
- 파일 이름은 규칙대로 짓는다. Flyway는 기본 설정에서 이름이 맞지 않는 파일을 오류 없이 건너뛴다. content-service는 이름 검사(`validate-migration-naming`)를 켜서, 그런 파일이 있으면 서비스가 뜨지 않는다.
- enum 컬럼은 `varchar`와 `CHECK`로 만든다. 값의 기준은 Java enum이고 `CHECK`의 목록을 거기에 맞춘다.

`MusicSchemaMigrationTest`가 PostgreSQL 17 컨테이너에 마이그레이션을 적용해 엔터티와 테이블이 맞는지, 건너뛴 파일이 없는지, `CHECK`의 값이 Java enum과 같은지 검사한다. 이 테스트가 컨테이너를 띄우므로 `./gradlew build`를 돌릴 때 Docker가 실행 중이어야 한다.

적용된 결과는 이렇게 본다.

```bash
docker compose exec postgres psql -U subart -d subart_content -c "select version, script, success from flyway_schema_history order by installed_rank"
docker compose exec postgres psql -U subart -d subart_content -c "\dt"
```

로컬 DB를 처음 상태로 되돌리려면 서비스를 멈추고 DB를 지웠다가 다시 만든다. 서비스를 다시 띄우면 Flyway가 모든 파일을 처음부터 적용한다.

```bash
# content-service의 DB만 다시 만든다
docker compose exec postgres psql -U subart -d subart -c "DROP DATABASE subart_content WITH (FORCE)" -c "CREATE DATABASE subart_content"

# 모든 서비스의 DB를 다시 만든다 (볼륨을 지운다)
docker compose down -v
docker compose up -d
```

## 공통 오류 응답

오류 응답은 모든 서비스가 같은 모양으로 낸다. RFC 9457 Problem Details에 `code`와 `errors`를 덧붙인 형식이고 `common` 모듈이 만든다.

```json
{
  "detail": "요청 값이 올바르지 않습니다.",
  "instance": "/music/artists",
  "status": 400,
  "title": "Bad Request",
  "code": "VALIDATION_FAILED",
  "errors": [
    { "field": "name", "message": "공백일 수 없습니다" }
  ]
}
```

| 필드 | 뜻 |
| --- | --- |
| `status`, `title` | HTTP 상태 |
| `detail` | 사람이 읽는 설명 |
| `instance` | 요청 경로 |
| `code` | 프런트와 다른 서비스가 분기하는 값. 한 번 정하면 바꾸지 않는다. Spring이 직접 내는 오류에는 상태 이름(`NOT_FOUND`, `METHOD_NOT_ALLOWED`)이 들어간다. |
| `errors` | 입력값 오류(`VALIDATION_FAILED`)일 때만 붙는다. |

응답의 `Content-Type`은 `application/problem+json`이다. `type`은 넣지 않는다. RFC 9457에서 `type`이 없으면 `about:blank`와 같다.

서비스에서 쓰는 방법:

1. `build.gradle`에 `implementation project(':common')`을 넣는다. Spring MVC 서비스에는 핸들러가 자동으로 등록된다.
2. 서비스의 오류 코드를 enum으로 만든다. `ErrorCode`를 구현하고 종류(`ErrorCategory`)를 고른다.
3. 규칙에 걸리면 domain이나 application에서 `throw new BusinessException(오류코드)`를 던진다. 종류가 상태 코드를 정한다.

| `ErrorCategory` | 상태 코드 | 쓰는 경우 |
| --- | --- | --- |
| `INVALID` | 400 | 입력값이나 요청이 규칙에 맞지 않는다 |
| `UNAUTHENTICATED` | 401 | 로그인이 필요하다 |
| `FORBIDDEN` | 403 | 역할이나 소유자가 아니다 |
| `NOT_FOUND` | 404 | 대상이 없다 |
| `CONFLICT` | 409 | 지금 상태에서는 할 수 없다 |
| `RATE_LIMITED` | 429 | 한도를 넘었다 |
| `UNAVAILABLE` | 503 | 필요한 다른 서비스가 답하지 못한다 |

오류 코드는 그 뜻을 함께 쓰는 범위 가운데 가장 좁은 곳에 둔다.

| 함께 쓰는 범위 | 두는 곳 | 지금 있는 코드 |
| --- | --- | --- |
| 모든 서비스 | `common` 모듈의 `CommonErrorCode`. 바꾸면 모든 서비스가 영향을 받으므로 어디서나 같은 뜻인 것만 둔다 | `VALIDATION_FAILED`(400), `LOGIN_REQUIRED`(401, 요청한 사람을 알 수 없다) |
| 한 서비스 안의 여러 도메인 | 그 서비스의 공통 패키지. content-service는 `ContentErrorCode` | `CREATOR_REQUIRED`(403, 창작자만 할 수 있다) |
| 한 도메인 | 그 도메인의 `domain` 패키지. 음악은 `MusicErrorCode` | `ARTIST_NOT_FOUND`(404) 등 |

메시지를 받아 처리하다 난 오류는 `ErrorCode.messageFailureKind()`로 구분한다. 받는 쪽은 이 구분으로 할 일을 고른다.

| 던져진 예외 | 구분 | 받는 쪽의 처리 |
| --- | --- | --- |
| `BusinessException`, `DUPLICATE`로 재정의한 코드 | `DUPLICATE` | 이미 처리된 요청이다. 성공으로 보고 넘어간다 |
| `BusinessException`, `RETRY`로 재정의한 코드 | `RETRY` | 먼저 와야 할 요청이 아직 오지 않았다. 잠시 뒤 다시 시도한다 |
| `BusinessException`, 재정의하지 않은 코드 | `REJECTED`(기본값) | 다시 시도하지 않고 별도 토픽으로 보낸다 |
| 그 밖의 예외 | 없음 | 일시적 실패로 보고 다시 시도한다 |

`messageFailureKind()`는 필요한 오류 코드만 재정의한다. 이미 처리된 중복을 뜻하면 `DUPLICATE`, 이벤트의 순서가 뒤바뀌어 잠시 뒤에는 처리할 수 있으면 `RETRY`를 돌려준다. 예: 정산은 환불 이벤트가 결제 확정보다 먼저 와서 배분이 없을 때(`ALLOCATION_NOT_FOUND`) `RETRY`다. 나머지 코드는 고치지 않는다. 이 구분은 HTTP 응답을 바꾸지 않는다. 구분에 따라 넘어가거나 다시 시도하거나 별도 토픽으로 보내는 수신 코드는 아직 없다. 다시 시도하는 횟수의 한도는 수신 코드를 만들 때 정한다.

성공 응답은 감싸지 않는다. DTO를 그대로 돌려주고, 상태 코드나 헤더를 바꿔야 할 때만 `ResponseEntity<T>`를 쓴다.

지금은 content-service에만 적용했다.

## 아직 넣지 않은 것

지금은 골격만 있다. 아래 항목은 팀에서 정하거나 구현하면서 추가한다.

**첫 엔터티를 만들기 전에 정할 것**

- 테이블 생성 방식 — content-service, settlement-service, order-service는 Flyway와 `ddl-auto: validate`로 정했다([DB 테이블](#db-테이블)). 다른 서비스는 `ddl-auto`가 기본값(none)이라 엔터티를 만들어도 테이블이 생기지 않는다. 같은 방식을 쓸지 정해 `config-repo/`의 설정에 반영한다.
- 테스트용 DB — content-service, settlement-service, order-service는 Testcontainers로 PostgreSQL을 띄운다. 다른 서비스는 `@DataJpaTest`가 기본적으로 내장 DB로 바꿔 실행하므로, H2 같은 내장 DB를 쓸지 Testcontainers를 쓸지 정해 의존성을 추가한다.
- 공통 응답 형식 — 오류 응답은 정했다([공통 오류 응답](#공통-오류-응답)). 성공 응답은 감싸지 않고 DTO를 그대로 돌려준다. 목록 응답의 모양은 아직 정하지 않았다.

**기능을 구현하면서 추가할 것**

- Redis — 로그인 세션(`auth:session`), 이어보기 캐시(`resume`), 게이트웨이의 세션 검증
- 서비스 간 호출(OpenFeign 등), 다른 서비스의 이벤트 발행과 수신 — order-service는 `outbox_event`에 저장한 이벤트를 Kafka로 보낸다
- 운영용 설정 저장소 — config-server는 지금 클래스패스의 파일을 읽는다(native)

## 협업

| 문서 | 내용 |
| --- | --- |
| [CONTRIBUTING.md](CONTRIBUTING.md) | 작업 흐름, 브랜치 이름, 커밋 메시지, 코드 규칙 |
| [이슈 템플릿 사용법](.github/ISSUE_TEMPLATE/README.md) | 이슈 작성부터 PR 병합까지의 단계별 설명 |
| [에이전트 작업 지침](.AGENTS/AGENT.md) | AI 코딩 에이전트가 따르는 규칙 |
