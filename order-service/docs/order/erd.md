# 주문 ERD

기준일 2026-12-28. 만든 테이블은 3개이고, `rental_entitlement`와 `outbox_event`는 아직 만들지 않았다. 처음 만든 `rental_entitlement`를 지우고 `order_item.ends_at`을 더하는 `V20261228_2__order_move_rental_period.sql`까지 반영한 모양이다. 이 문서와 `order-service`의 마이그레이션이 다르면 마이그레이션이 맞다. 컬럼과 제약은 주문·결제 담당자끼리 정리한 안이며, 바꾸려면 새 마이그레이션이 필요하다.

dbdiagram.io에서 보려면 [order-erd.dbml](order-erd.dbml)을 붙여 넣는다. 테이블을 바꾸면 그 파일도 함께 고친다.

상태가 바뀌는 조건은 [spec.md의 3장](spec.md#3-상태-전이), 미정(Q번호)은 [open-questions.md](../open-questions.md)에 있다.

```mermaid
erDiagram
    orders ||--|{ order_item : "order_id"
    order_item ||--o| rental_entitlement : "order_item_id"
    cart_item {
        uuid id PK
        uuid member_id "복합 UQ"
        uuid unit_id "복합 UQ"
        timestamptz created_at
    }
    orders {
        uuid id PK
        uuid member_id
        varchar order_no UK
        numeric total_amount
        varchar status
        timestamptz created_at
    }
    order_item {
        uuid id PK
        uuid order_id FK
        uuid member_id "부분 UQ"
        uuid unit_id "부분 UQ"
        uuid creator_id
        numeric price
        bigint duration_seconds
        varchar status
        timestamptz ends_at "NULL 가능"
    }
    rental_entitlement {
        uuid id PK
        uuid order_item_id "FK, UQ"
        uuid member_id
        uuid unit_id
        timestamptz starts_at
        timestamptz ends_at
        timestamptz first_read_at "NULL 가능"
        timestamptz revoked_at "NULL 가능"
        bigint event_sequence
    }
    outbox_event {
        uuid id PK
        varchar aggregate_type
        uuid aggregate_id
        varchar event_type
        json payload
        timestamptz published_at
        timestamptz created_at
    }
```

`cart_item`과 `outbox_event`는 다른 테이블과 연결하지 않는다. 주문할 때 서버가 그 시점의 가격을 읽어 `order_item`을 새로 만든다.

## 컬럼

만든 테이블에 DB 기본값은 없다. 모든 `id`는 UUID 기본 키다.

### `cart_item`: 장바구니에 담은 회차 하나

| 컬럼 | 자료형 | NULL | 설명 |
|---|---|---|---|
| `id` | `uuid` | 불가 | |
| `member_id` | `uuid` | 불가 | 회원 |
| `unit_id` | `uuid` | 불가 | 회차 |
| `created_at` | `timestamptz` | 불가 | 담은 시각 |

### `orders`: 주문 한 건

| 컬럼 | 자료형 | NULL | 설명 |
|---|---|---|---|
| `id` | `uuid` | 불가 | |
| `member_id` | `uuid` | 불가 | 회원 |
| `order_no` | `varchar(255)` | 불가 | 고객 화면과 문의 응대에 쓰는 번호. 한국 날짜와 무작위 8자리. 예: `20261229-7K3M9QXT` (Q11) |
| `total_amount` | `numeric(19,2)` | 불가 | 항목 `price`의 합 |
| `status` | `varchar(255)` | 불가 | `PENDING`, `PAID`, `FAILED` |
| `created_at` | `timestamptz` | 불가 | 주문 시각 |

### `order_item`: 주문 안의 회차 하나. 환불 단위

| 컬럼 | 자료형 | NULL | 설명 |
|---|---|---|---|
| `id` | `uuid` | 불가 | |
| `order_id` | `uuid` | 불가 | `orders.id` |
| `member_id` | `uuid` | 불가 | 회원. 부분 유니크에 필요하고, 조인 없이 조회하려고 복사한다 |
| `unit_id` | `uuid` | 불가 | 회차. 부분 유니크와 대여 중인지 확인할 때 쓴다 |
| `creator_id` | `uuid` | 불가 | 주문 시점의 창작자 |
| `price` | `numeric(19,2)` | 불가 | 주문 시점의 가격. 회차마다 다를 수 있다 |
| `duration_seconds` | `bigint` | 불가 | 주문 시점의 대여 시간(초). 모든 회차가 같다 |
| `status` | `varchar(255)` | 불가 | `PENDING`, `PAID`, `CANCELED`, `REFUNDED` |
| `ends_at` | `timestamptz` | 가능 | 대여가 끝나는 시각. 결제가 확정될 때 채운다. 대여 중인 회차의 재주문을 막는 데 쓴다 |

### `rental_entitlement`: 회차 하나의 대여 이용권

**아직 만들지 않았다.** PR 83에서 지웠고, 원본을 주문에 두기로 해서 소설 담당이 [이슈 91](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/91)에서 새 마이그레이션으로 다시 만든다. 아래는 그 계획에 맞춘 제안이다.

| 컬럼 | 자료형 | NULL | 설명 |
|---|---|---|---|
| `id` | `uuid` | 불가 | `content-service`가 `rentalEntitlementId`로 쓴다 |
| `order_item_id` | `uuid` | 불가 | `order_item.id`. 유니크 |
| `member_id` | `uuid` | 불가 | 회원 |
| `unit_id` | `uuid` | 불가 | 회차 |
| `starts_at` | `timestamptz` | 불가 | 결제 승인 시각 |
| `ends_at` | `timestamptz` | 불가 | 대여가 끝나는 시각. `order_item.ends_at`과 같은 값이다 |
| `first_read_at` | `timestamptz` | 가능 | 첫 열람 시각의 사본. `content-service`가 알리면 채우고 화면 안내에만 쓴다 |
| `revoked_at` | `timestamptz` | 가능 | 환불이 완료돼 회수한 시각 |
| `event_sequence` | `bigint` | 불가 | 이 이용권의 이벤트에 붙이는 순번. 이벤트를 쓸 때마다 1씩 커진다 |

(`member_id`, `unit_id`, `ends_at`)에 인덱스를 둔다. 첫 열람의 원본은 `content-service`에 있다. 이벤트가 늦을 수 있으므로 `first_read_at`으로 환불을 판단하지 않는다.

### `outbox_event`: 다른 서비스에 보낼 이벤트 하나

**아직 만들지 않았다.** 이벤트를 보내는 릴레이와 함께 [이슈 91](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/91)에서 만든다. 그 계획은 아래에 순번, 요청 번호, 시도 횟수, 마지막 오류를 더한다. NULL 칸의 "미정"은 설계안에 적혀 있지 않은 것이다. (Q23)

| 컬럼 | 자료형 | NULL | 설명 |
|---|---|---|---|
| `id` | `uuid` | 불가 | |
| `aggregate_type` | `varchar` | 미정 | `PAYMENT`, `REFUND`, `RENTAL_ENTITLEMENT` |
| `aggregate_id` | `uuid` | 미정 | 결제, 환불, 이용권의 식별자 |
| `event_type` | `varchar` | 미정 | 결제 확정, 환불 요청·거절·완료, 이용권 생성·복원·회수 |
| `payload` | `json` | 미정 | 이벤트 내용. [결제 spec.md의 9장](../payment/spec.md#9-다른-서비스에-보내는-이벤트) |
| `published_at` | `timestamptz` | 가능 | 발행 시각. 비어 있으면 아직 보내지 않은 것이다 |
| `created_at` | `timestamptz` | 미정 | 만든 시각 |

`outbox_event`는 다른 서비스도 쓸 이름이라 팀 확인을 기다린다. 팀 README에는 `outbox_events`로 적혀 있다. (Q28)

## 상태값

| enum | 값 | 뜻 |
|---|---|---|
| `OrderStatus` | `PENDING` | 결제 대기 |
| | `PAID` | 결제 확정. 항목을 환불해도 유지한다 |
| | `FAILED` | 결제 거절, 만료, 새 주문으로 교체 |
| `OrderItemStatus` | `PENDING` | 결제 대기 |
| | `PAID` | 결제 확정 |
| | `CANCELED` | 결제되지 않고 끝남 |
| | `REFUNDED` | 환불 완료 |

## 제약과 인덱스

| 테이블 | 제약 | 이름 | 이유 |
|---|---|---|---|
| `cart_item` | `UNIQUE (member_id, unit_id)` | `uq_cart_item_member_unit` | 같은 회차를 두 번 담지 못한다 |
| `orders` | `UNIQUE (order_no)` | `uq_orders_order_no` | 주문번호 중복을 막는다 |
| `orders` | `INDEX (member_id, created_at, id)` | `ix_orders_member_created_at` | 주문 내역을 최신순으로 읽는다 |
| `orders` | `CHECK (total_amount > 0)` | `ck_orders_total_amount` | |
| `order_item` | `FK (order_id) → orders (id)` | `fk_order_item_orders` | |
| `order_item` | `UNIQUE (member_id, unit_id) WHERE status = 'PENDING'` | `uq_order_item_member_unit_pending` | 같은 회차의 결제 대기 항목은 하나다 |
| `order_item` | `CHECK (price > 0)` | `ck_order_item_price` | |
| `order_item` | `CHECK (duration_seconds > 0)` | `ck_order_item_duration_seconds` | |
| `order_item` | `CHECK ((status IN ('PAID', 'REFUNDED')) = (ends_at IS NOT NULL))` | `ck_order_item_ends_at` | 결제가 확정된 항목에만 끝나는 시각이 있다 |
| `order_item` | `INDEX (member_id, unit_id, ends_at) WHERE status = 'PAID'` | `ix_order_item_member_unit_ends_at_paid` | 대여 중인지 확인한다. 유니크가 아니다 |

`orders.status`와 `order_item.status`에는 위 상태값만 허용하는 CHECK(`ck_orders_status`, `ck_order_item_status`)가 있다. 0원 회차를 주문으로 처리하려면 금액 CHECK를 바꿔야 한다.

## DB에 FK를 걸지 않는 참조

| 컬럼 | 가리키는 것 |
|---|---|
| `member_id` | 회원 (user-service) |
| `unit_id` | 회차 (content-service) |
| `creator_id` | 창작자 (user-service) |
| `payment.order_id` → `orders.id` | 결제 패키지가 식별자만 갖는다 |
| `refund.order_item_id` → `order_item.id` | 결제 패키지가 식별자만 갖는다 |
| `outbox_event.aggregate_id` | 결제나 환불 (결제 패키지), 또는 `rental_entitlement.id` |
| `refund.rental_entitlement_id` → `rental_entitlement.id` | 결제 패키지가 식별자만 갖는다 |

정산은 `order_item.id`를 `allocation.order_item_id`로 받는다. (팀) `content-service`는 `rental_entitlement.id`를 열람 자격의 식별자로 쓴다. (소설 쪽 초안)

## 테이블을 만들 때

결제 테이블에도 똑같이 적용한다.

| 항목 | 규칙 |
|---|---|
| 스키마 | 주문과 결제 모두 기본 스키마에 둔다. 경계는 패키지로 지킨다 |
| 생성 방식 | Flyway SQL. JPA는 `ddl-auto: validate` (팀) |
| 이름 | 단수형. `orders`는 단수형이 SQL 예약어라 복수형으로 둔다 |
| 시각 | `timestamptz`, Java `Instant` |
| enum | `varchar(255)`와 CHECK. 값의 기준은 Java enum (팀) |
| 식별자 | 객체를 만들 때 `common`의 `UuidV7`로 넣는다 (팀) |
| 금액 | `numeric(19,2)`, `BigDecimal`. `common`의 `Amounts`를 쓴다 (팀) |

## 만들지 않는 테이블

- `carts`: `cart_item`이 회원을 직접 가리키므로 묶음을 따로 두지 않는다.
- `rental_term_versions`: 가격과 대여 시간을 `order_item`에 주문 시점 값으로 남긴다.
- `permanent_entitlements`: 음악 소장을 이번 MVP에서 뺐다.
