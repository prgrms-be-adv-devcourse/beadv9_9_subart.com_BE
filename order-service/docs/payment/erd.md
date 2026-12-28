# 결제 ERD

기준일 2026-12-28. **테이블은 아직 없다.** 테이블 목록은 팀 확인을 마쳤고, 컬럼은 주문·결제 담당자끼리 정리한 안이라 결제 담당의 확인이 필요하다.

처리 흐름과 규칙은 [spec.md](spec.md), 미정(Q번호)은 [open-questions.md](../open-questions.md)에 있다.

```mermaid
erDiagram
    payment ||--o{ refund : "payment_id"
    payment ||--o{ payment_history : "payment_id"
    wallet ||--o{ wallet_history : "wallet_id"
    payment |o--o{ wallet_history : "payment_id"
    refund |o--o{ wallet_history : "refund_id"
    payment {
        uuid id PK
        uuid member_id "복합 UQ"
        varchar purpose
        varchar idempotency_key "복합 UQ, 충전만"
        varchar method
        uuid order_id UK "FK 없음"
        varchar pg_order_id UK
        varchar payment_key UK
        numeric amount
        varchar status
        timestamptz approved_at
        timestamptz created_at
    }
    refund {
        uuid id PK
        uuid payment_id FK
        uuid order_item_id UK "FK 없음"
        numeric amount
        varchar status
        timestamptz created_at
        timestamptz completed_at
    }
    wallet {
        uuid id PK
        uuid member_id UK
        numeric cash_balance
        bigint point_balance
    }
    wallet_history {
        uuid id PK
        uuid wallet_id FK
        varchar kind
        varchar type
        numeric amount
        uuid payment_id FK
        uuid refund_id FK
        timestamptz created_at
    }
    payment_history {
        uuid id PK
        uuid payment_id FK
        varchar from_status
        varchar to_status
        varchar reason
        timestamptz created_at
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

## 컬럼

모든 `id`는 UUID 기본 키다. NULL 칸의 "미정"은 설계안에 적혀 있지 않은 것이다. (Q23) 기본값은 적힌 곳에만 있다. `varchar`의 길이도 설계안에 없다.

### `payment`: 결제 한 건. 회차 결제 또는 캐시 충전

| 컬럼 | 자료형 | NULL | 설명 |
|---|---|---|---|
| `id` | `uuid` | 불가 | |
| `member_id` | `uuid` | 불가 | 회원 |
| `purpose` | enum | 불가 | `UNIT`, `CHARGE` |
| `idempotency_key` | `varchar` | 가능 | 충전에만 채운다 |
| `method` | enum | 가능 | `PG`, `DEPOSIT`. 결제 시작 전에는 비어 있다 |
| `order_id` | `uuid` | 가능 | `orders.id`. 충전은 비운다 |
| `pg_order_id` | `varchar` | 가능 | 우리 서버가 만들어 PG에 보내는 번호. 예치금 결제는 비운다 |
| `payment_key` | `varchar` | 가능 | PG가 발급하는 거래 ID. 승인·취소·조회에 쓴다. 예치금 결제는 비운다. 암호화와 유니크를 함께 쓰는 방법은 미정 (Q8) |
| `amount` | `numeric(19,2)` | 불가 | 결제 금액 |
| `status` | enum | 불가 | 결제 상태 |
| `approved_at` | `timestamptz` | 가능 | PG가 승인한 시각. 예치금 결제는 서버가 차감한 시각. 확정 전에는 비어 있다 |
| `created_at` | `timestamptz` | 미정 | 만든 시각 |

결제 종류에 따라 비는 컬럼:

| 컬럼 | 카드로 회차 결제 | 예치금으로 회차 결제 | 카드로 충전 |
|---|---|---|---|
| `purpose` | `UNIT` | `UNIT` | `CHARGE` |
| `method` | `PG` | `DEPOSIT` | `PG` |
| `order_id` | 있음 | 있음 | null |
| `pg_order_id`, `payment_key` | 있음 | null | 있음 |
| `idempotency_key` | null | null | 있음 |

### `refund`: 회차 하나의 환불. 결제 하나에 여러 건이 붙을 수 있다

| 컬럼 | 자료형 | NULL | 설명 |
|---|---|---|---|
| `id` | `uuid` | 불가 | |
| `payment_id` | `uuid` | 불가 | `payment.id` |
| `order_item_id` | `uuid` | 미정 | `order_item.id`. 유니크라서 회차마다 환불 행은 하나다. 거절 뒤 재요청은 정산과 충돌한다 (Q4) |
| `amount` | `numeric(19,2)` | 불가 | 환불 금액 |
| `status` | enum | 불가 | 환불 상태 |
| `created_at` | `timestamptz` | 미정 | 요청 시각 |
| `completed_at` | `timestamptz` | 가능 | 완료 시각. 완료 전에는 비어 있다 |

### `wallet`: 회원 한 명의 지갑

| 컬럼 | 자료형 | NULL | 기본값 | 설명 |
|---|---|---|---|---|
| `id` | `uuid` | 불가 | | |
| `member_id` | `uuid` | 불가 | | 회원 |
| `cash_balance` | `numeric(19,2)` | 불가 | 0 | 캐시 잔액 |
| `point_balance` | `bigint` | 불가 | 0 | 포인트 잔액. 금액이 아니라 수량이다. 원 미만 처리는 미정 (Q7) |

### `wallet_history`: 캐시나 포인트 잔액이 바뀐 한 번

| 컬럼 | 자료형 | NULL | 설명 |
|---|---|---|---|
| `id` | `uuid` | 불가 | |
| `wallet_id` | `uuid` | 불가 | `wallet.id` |
| `kind` | enum | 불가 | `CASH`, `POINT` |
| `type` | enum | 불가 | `CHARGE`, `REWARD`, `USE`, `REFUND` |
| `amount` | `numeric(19,2)` | 불가 | 캐시와 포인트를 함께 담는다 |
| `payment_id` | `uuid` | 가능 | `payment.id`. 환불 이력은 비운다. 한 결제에서 여러 번 환불할 수 있기 때문이다 |
| `refund_id` | `uuid` | 가능 | `refund.id`. 환불 이력에만 채운다 |
| `created_at` | `timestamptz` | 미정 | 바뀐 시각 |

`kind`별 이력을 합하면 `wallet`의 잔액과 같아야 한다.

### `payment_history`: 결제 상태가 바뀐 한 번

| 컬럼 | 자료형 | NULL | 설명 |
|---|---|---|---|
| `id` | `uuid` | 불가 | |
| `payment_id` | `uuid` | 불가 | `payment.id` |
| `from_status` | `varchar` | 미정 | 이전 상태. 최초 `READY`를 남길지는 미정 (Q25) |
| `to_status` | `varchar` | 미정 | 바뀐 상태 |
| `reason` | `varchar` | 미정 | 실패 이유. 코드 값으로 둘지는 미정 (Q25) |
| `created_at` | `timestamptz` | 미정 | 바뀐 시각 |

### `outbox_event`: 다른 서비스에 보낼 이벤트 하나

| 컬럼 | 자료형 | NULL | 설명 |
|---|---|---|---|
| `id` | `uuid` | 불가 | |
| `aggregate_type` | `varchar` | 미정 | `PAYMENT` 또는 `REFUND` |
| `aggregate_id` | `uuid` | 미정 | 결제나 환불의 식별자 |
| `event_type` | `varchar` | 미정 | 결제 확정, 환불 요청·거절·완료 |
| `payload` | `json` | 미정 | 이벤트 내용. [spec.md의 9장](spec.md#9-다른-서비스에-보내는-이벤트) |
| `published_at` | `timestamptz` | 가능 | 발행 시각. 비어 있으면 아직 보내지 않은 것이다 |
| `created_at` | `timestamptz` | 미정 | 만든 시각 |

`outbox_event`는 다른 서비스도 쓸 이름이라 팀 확인을 기다린다. 팀 README에는 `outbox_events`로 적혀 있다. (Q28)

## 상태값

| enum | 값 | 뜻 |
|---|---|---|
| `payment_purpose` | `UNIT` | 회차 결제 |
| | `CHARGE` | 캐시 충전 |
| `payment_method` | `PG` | 카드 |
| | `DEPOSIT` | 예치금(캐시와 포인트) |
| `payment_status` | `READY` | 결제 시작 전 |
| | `APPROVING` | PG 승인 요청 중 |
| | `CONFIRMED` | 확정 |
| | `FAILED` | 거절, 만료, 새 주문으로 교체. 이유는 `payment_history.reason`에만 남는다 |
| | `UNKNOWN` | PG 응답 없음. 조회해 확정한다 |
| `refund_status` | `REQUESTED` | 이용권 회수나 PG 취소를 기다리는 중. 둘을 어떻게 구분할지는 미정 (Q31) |
| | `COMPLETED` | 완료 |
| | `FAILED` | 이미 읽어서 회수하지 못했거나 PG가 거절 |
| | `UNKNOWN` | PG 응답 없음. 조회해 확정한다 |
| `wallet_kind` | `CASH`, `POINT` | 캐시, 포인트 |
| `wallet_history_type` | `CHARGE` | 캐시 충전 |
| | `REWARD` | 충전 보너스 포인트 |
| | `USE` | 결제에 사용 |
| | `REFUND` | 환불로 복원 |

## 제약

| 테이블 | 제약 | 막는 것 |
|---|---|---|
| `payment` | `UNIQUE (order_id)` | 한 주문에 결제 두 건 |
| `payment` | `UNIQUE (member_id, idempotency_key)` | 충전 중복 |
| `payment` | `UNIQUE (pg_order_id)`, `UNIQUE (payment_key)` | PG 거래 중복 |
| `refund` | `UNIQUE (order_item_id)` | 같은 회차를 두 번 환불 |
| `wallet` | `UNIQUE (member_id)` | 회원에게 지갑 두 개 |
| `wallet` | `CHECK (cash_balance >= 0)`, `CHECK (point_balance >= 0)` | 음수 잔액 |
| `wallet_history` | `UNIQUE (payment_id, kind, type)` | 같은 결제를 두 번 반영 |
| `wallet_history` | `UNIQUE (refund_id, kind)` | 같은 환불을 두 번 반영 |

FK는 `refund.payment_id`, `payment_history.payment_id`, `wallet_history.payment_id` → `payment.id`, `wallet_history.wallet_id` → `wallet.id`, `wallet_history.refund_id` → `refund.id`다.

## DB에 FK를 걸지 않는 참조

| 컬럼 | 가리키는 것 |
|---|---|
| `payment.order_id` | `orders.id` (주문 패키지) |
| `refund.order_item_id` | `order_item.id` (주문 패키지) |
| `member_id` | 회원 (user-service) |

정산은 `payment.id`를 `payout_hold.payment_id`로 받는다. (팀)

테이블을 만들 때의 규칙은 [주문 erd.md](../order/erd.md#테이블을-만들-때)와 같다.

## 만들지 않는 테이블

- `refund_items`: 환불 한 건이 회차 하나라서 나눌 항목이 없다.
- `point_accounts`, `point_entries`: 포인트를 캐시와 함께 `wallet`, `wallet_history`에 둔다.
- `provider_events`: PG 웹훅을 받지 않는다.
- `wallet_lot`: 충전 건별로 잔액을 나누지 않는다.
