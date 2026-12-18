# beadv9_9_subart.com_BE
프로그래머스 백엔드 단기심화 9기 subart.com 백엔드 레파지토리입니다.

## 기술 스택

Java 21 · Spring Boot 4.2.0 · Spring Cloud 2026.0.0 (Gateway · Config · Netflix Eureka) · Spring Data JPA · PostgreSQL 17 · Gradle 9.9.3 멀티 모듈

## 모듈 구성

| 인프라 서버 | 포트 | 역할 |
| --- | --- | --- |
| `eureka-server` | 8761 | 서비스 등록·탐색 |
| `config-server` | 8888 | 중앙 설정 (`config-repo/`의 YAML을 각 서비스에 배달) |
| `gateway-server` | 8080 | 단일 진입점, 경로별 라우팅 |

| 도메인 서비스 | 포트 | DB | ERD v1.16 설계 영역 | 소유 테이블 |
| --- | --- | --- | --- | --- |
| `user-service` | 8081 | `subart_user` | 01 계정과 권리 + 08 OAuth 인증 인프라 | users, creators, series_favorites, creator_follows, user_blocks, user_reports, user_report_actions, user_sanctions, oauth_accounts |
| `content-service` | 8082 | `subart_content` | 02 콘텐츠 | series, seasons, units, unit_versions, unit_assets, feedback, comment_likes, reviews, banner_placements, content_reports, content_report_actions |
| `payment-service` | 8083 | `subart_payment` | 03 중 결제·환불·포인트, 06 중 결제사 이벤트 | payments, refunds, refund_items, point_accounts, point_entries, provider_events |
| `settlement-service` | 8084 | `subart_settlement` | 05 배분과 지급 | allocations, adjustments, payout_entries, payout_holds, payout_requests, ad_revenues, monthly_settlements, monthly_settlement_items |
| `order-service` | 8085 | `subart_order` | 03 중 장바구니·주문·이용권 | carts, cart_items, orders, order_items, rental_term_versions, rental_entitlements |
| `policy-service` | 8086 | `subart_policy` | 06 중 정책 버전·감사 기록 | policy_versions, audit_events |
| `consumption-service` | 8087 | `subart_consumption` | 04 감상 기록 | consumption_sessions, consumption_events, consumption_progress, bookmarks |
| `notification-service` | 8088 | `subart_notification` | 07 알림 | notification_preferences, report_notifications |

ERD의 49개 테이블 가운데 `outbox_events`만 위 표에 없다. 업무 데이터와 같은 트랜잭션으로 저장해야 하므로 이벤트를 발행하는 서비스의 DB에 각각 둔다.

### ERD 영역을 모듈로 옮긴 기준

- **OAuth(08)는 user-service 안에 둔다** (`com.subart.user.infrastructure.oauth`). 가입할 때 `users`와 `oauth_accounts`를 한 트랜잭션으로 저장해야 하고, 로그인 직후 회원 상태(ACTIVE)와 역할을 확인해야 해서 로그인은 계정 도메인과 늘 함께 움직인다. 서비스를 나누면 가입마다 분산 트랜잭션이 생기는데, 소유 테이블은 하나뿐이고 따로 배포·확장할 이유가 아직 없다. 설계 문서도 OAuth를 업무 도메인이 아닌 인증 인프라로 규정하므로 infrastructure 어댑터로 두고, 패키지 경계를 유지해 나중에 떼어 낼 수 있게 했다.
- **장바구니·주문·결제(03)는 둘로 나눴다.** 선택 목록과 주문, 주문 항목과 1:1인 이용권, 둘이 참조하는 대여 조건은 order-service가 갖는다. PG와 맞닿는 결제·환불과 포인트 원장은 payment-service가 갖는다.
- **공통 기록(06)은 성격별로 나눴다.** 정책 버전·감사 기록은 policy-service, 결제사 이벤트는 결제와 함께 처리하므로 payment-service, 발행 대기 이벤트는 각 서비스가 갖는다.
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

의존 방향은 `presentation → application → domain`이다. `infrastructure`는 application·domain이 정의한 인터페이스를 구현한다. 계층별 책임과 소유 테이블은 각 패키지의 `package-info.java`에 적혀 있다.

## 로컬 실행

JDK 21과 Docker가 필요하다. eureka-server와 config-server를 먼저 띄운다.

```bash
docker compose up -d                  # PostgreSQL 17 — 서비스별 DB를 자동으로 만든다
./gradlew :eureka-server:bootRun      # :8761
./gradlew :config-server:bootRun      # :8888
./gradlew :gateway-server:bootRun     # :8080
./gradlew :user-service:bootRun       # :8081 — 필요한 서비스만 띄운다
```

서비스를 띄운 직후에는 게이트웨이가 Eureka 명부를 받아 올 때까지 1분가량 503이 날 수 있다.

| 환경 변수 | 기본값 | 쓰는 곳 |
| --- | --- | --- |
| `CONFIG_SERVER_URL` | `http://localhost:8888` | 게이트웨이, 도메인 서비스 |
| `EUREKA_URL` | `http://localhost:8761/eureka` | 게이트웨이, 도메인 서비스 |
| `DB_HOST` | `localhost` | 도메인 서비스 |
| `DB_PORT` | `5432` | 도메인 서비스, docker compose |
| `DB_USERNAME` / `DB_PASSWORD` | `subart` / `subart` | 도메인 서비스, docker compose |

5432 포트를 이미 쓰고 있다면 `DB_PORT=5433 docker compose up -d`로 띄우고, 서비스를 실행하는 터미널에도 같은 `DB_PORT`를 지정한다.

## 설정

각 모듈의 `application.yml`에는 이름과 Config Server 주소만 둔다. 나머지는 `config-server/src/main/resources/config-repo/`에서 관리한다.

| 파일 | 내용 |
| --- | --- |
| `application.yml` | 모든 서비스 공통 (Eureka 주소, actuator, JPA 기본값) |
| `gateway-server.yml` | 게이트웨이 포트와 라우트 |
| `<서비스 이름>.yml` | 서비스별 포트와 DB 접속 정보 |

설정을 고친 뒤에는 config-server와 그 설정을 받는 서비스를 다시 실행한다. 게이트웨이 라우트는 개발자용 계획서 v1.16 §5 "API 계약 초안"의 경로를 소유 서비스에 연결한 것이므로 API가 바뀌면 `gateway-server.yml`도 함께 고친다.

## 아직 넣지 않은 것

- Redis — 로그인 세션(`auth:session`), 이어보기 캐시(`resume`), 게이트웨이의 세션 검증
- DB 스키마 관리 — 엔터티와 마이그레이션 도구가 없고 `ddl-auto`는 기본값(none)이다
- 서비스 간 호출(OpenFeign 등), 메시지 브로커, 아웃박스 발행
- 운영용 설정 저장소 — config-server는 지금 클래스패스의 파일을 읽는다(native)

## 협업

브랜치·커밋·PR 규칙은 [CONTRIBUTING.md](CONTRIBUTING.md)를 따른다.
