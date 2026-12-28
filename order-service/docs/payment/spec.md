# 결제 구현 기준

기준일 2026-12-28. 결제, 충전, 환불이 지킬 규칙은 이 문서에만 적는다. 다른 문서는 여기로 링크한다.

| 문서 | 내용 |
|---|---|
| [erd.md](erd.md) | 테이블, 컬럼, 제약 |
| [usecases.md](usecases.md) | 흐름과 시퀀스 다이어그램. 처음 보는 사람은 여기부터 읽는다 |
| [주문 spec.md](../order/spec.md) | 주문, 이용권, 열람의 규칙 |
| [open-questions.md](../open-questions.md) | 아직 정하지 않은 것(Q번호)과 팀 확인 상태 |

**지금 상태:** 구현하지 않았고 테이블도 없다. **아직 이 문서만으로 구현할 수 없다.** API 경로, 요청과 응답 모양, 오류 코드, 인수 조건이 정해지지 않았다. (Q6) 정해지면 `api.md`를 만든다.

주문·결제 담당자끼리 정리한 안이며 결제 담당의 확인이 필요하다. `팀`은 팀 저장소의 코드나 규칙에서 온 것이다. 읽는 법은 [주문 spec.md](../order/spec.md#읽는-법)와 같다.

## 1. 범위

| 한다 | 하지 않는다 |
|---|---|
| 카드(PG)로 회차 결제, 예치금으로 회차 결제 | 카드와 예치금을 섞은 결제 |
| 캐시 충전과 보너스 포인트 지급 | 충전 환불 |
| 회차 단위 환불 | 운영자 환불 |
| 결제 만료와 결과를 모르는 결제의 확정 | PG 웹훅 수신. 승인 응답과 조회로 확정한다 |
| 잔액과 이용 내역 조회 | 포인트 만료, 출석·이벤트 지급 |
| 정산에 보낼 이벤트 기록 | 정산 처리 |

## 2. 상태 전이

모든 전이는 이전 상태가 맞을 때만 바꾸는 조건부 업데이트로 하고, 같은 트랜잭션에서 `payment_history`를 남긴다.

### 결제

| 전이 | 언제 |
|---|---|
| → `READY` | 주문 생성 또는 충전 요청 |
| `READY` → `APPROVING` | PG 승인을 부르기 전. 커밋한 뒤 부른다 |
| `READY` → `CONFIRMED` | 예치금 결제 |
| `READY` → `FAILED` | 30분 만료, 겹치는 새 주문으로 교체 |
| `APPROVING` → `CONFIRMED` / `FAILED` | PG 승인 / 거절 |
| `APPROVING` → `UNKNOWN` | PG 응답 없음 |
| `APPROVING`·`UNKNOWN` → `CONFIRMED` / `FAILED` | PG에 조회한 결과 |

### 환불

| 전이 | 언제 |
|---|---|
| → `REQUESTED` | 카드 결제의 환불 요청 |
| → `COMPLETED` | 예치금 결제의 환불. 바로 끝난다 |
| `REQUESTED` → `COMPLETED` / `FAILED` | PG 부분 취소 성공 / 거절 |
| `REQUESTED` → `UNKNOWN` | PG 응답 없음 |
| `UNKNOWN` → `COMPLETED` / `FAILED` | PG에 조회한 결과 |

`FAILED` 뒤의 재요청은 미정이다. (Q4)

## 3. 카드로 회차 결제

1. 주문이 만들어질 때 `READY` 결제가 함께 생긴다.
2. 독자가 PG 결제창에서 인증하고 승인을 요청한다.
3. 요청에 담긴 주문번호나 금액이 저장한 값과 다르면 PG를 부르지 않고 거절한다. 클라이언트가 보낸 금액은 위조될 수 있다.
4. `READY` → `APPROVING`으로 바꾸고 커밋한다. 0건이면 PG를 부르지 않는다.
5. PG에 승인을 요청한다. 트랜잭션 밖이다.
6. 결과를 반영한다.

| PG 결과 | 한 트랜잭션에서 하는 일 |
|---|---|
| 승인 | 결제 `CONFIRMED`, 주문의 `confirmPaid` 호출(주문·항목 `PAID`, 이용권 생성, 장바구니 정리), `PaymentConfirmed` 기록 |
| 거절 | 결제 `FAILED`, 주문의 `fail` 호출(주문 `FAILED`, 항목 `CANCELED`) |
| 응답 없음 | 결제 `UNKNOWN`. 주문은 `PENDING`으로 둔다 |

`confirmPaid`가 `FAILED` 주문을 만나면 예외로 롤백한다. 그 뒤 승인된 돈을 어떻게 처리할지는 미정이다. (Q24)

## 4. 예치금으로 회차 결제

PG를 부르지 않고 트랜잭션 하나로 끝낸다.

1. 독자가 사용할 포인트를 입력한다. 자동으로 차감하지 않는다.
2. 포인트가 0 이상이고 `min(사용 가능 포인트, 결제 금액)` 이하인지 확인한다. 나머지는 캐시로 낸다.
3. 결제를 `READY` → `CONFIRMED`로 바꾼다. 0건이면 거절한다.
4. 조건부 업데이트 한 번으로 차감한다. 0건이면 잔액 부족으로 거절하고 충전을 안내한다.

   ```sql
   UPDATE wallet
      SET cash_balance = cash_balance - :cash, point_balance = point_balance - :point
    WHERE id = :id AND cash_balance >= :cash AND point_balance >= :point
   ```

5. `USE` 이력을 `kind`마다 한 줄씩 남긴다.
6. `confirmPaid`를 호출하고 `PaymentConfirmed`를 기록한다.

3~6 가운데 하나라도 실패하면 모두 롤백한다. 같은 주문을 카드와 예치금으로 동시에 내도 `READY`를 먼저 바꾼 쪽만 성공한다.

## 5. 캐시 충전

1. 클라이언트가 충전 화면마다 멱등키를 하나 만들어 보낸다.
2. 같은 키가 이미 있으면 기존 결제를 돌려준다. 금액이 다르면 거절한다.
3. `purpose = CHARGE`인 `READY` 결제를 만든다.
4. 승인 과정은 3장의 2~5와 같다.
5. 승인되면 한 트랜잭션에서 결제 `CONFIRMED`, `cash_balance`와 `point_balance` 증가, `CHARGE`·`REWARD` 이력을 반영한다.

- 보너스 포인트는 충전액의 5%다. 비율은 임의 값이고(Q19) 원 미만 처리는 미정이다. (Q7)
- 거절되면 잔액은 바뀌지 않는다. 응답이 없으면 `UNKNOWN`으로 두고 조회해 확정한다.
- 매출이 아니므로 정산 이벤트를 보내지 않는다.

## 6. 만료와 결과를 모르는 결제

| 남은 상태 | 처리 |
|---|---|
| `READY`, 만든 지 30분 경과 (Q18) | 결제 `FAILED`, 주문의 `fail` 호출. 충전은 결제만 바꾼다 |
| `APPROVING`, `UNKNOWN` | 이미 청구됐을 수 있어 만료시키지 않는다. PG에 조회해 승인됐으면 3장의 승인 처리, 아니면 `FAILED` |

만료와 승인 요청이 겹치면 `READY`를 먼저 바꾼 쪽만 성공한다. 조회 주기와 `APPROVING`을 얼마나 기다린 뒤 조회할지는 미정이다. (Q18)

## 7. 회차 환불

조건: 결제 후 7일 이내이고 한 번도 읽지 않은 회차. 회차 단위로 전액을 낸 곳으로 돌려준다. 대여 기간이 끝난 미열람 회차는 미정이다. (Q9)

| 단계 | 예치금 결제 | 카드 결제 |
|---|---|---|
| 1 | `startRefund` 호출 (`revoked_at` 기록) | `startRefund` 호출, 환불 `REQUESTED`, `RefundRequested` 기록 |
| 2 | 잔액 복원, `REFUND` 이력 | PG 부분 취소 요청 |
| 3 | 환불 `COMPLETED`, `completeRefund` 호출, `RefundCompleted` 기록 | 성공: 환불 `COMPLETED`, `completeRefund` 호출, `RefundCompleted` 기록 |
| 거절 | 해당 없음 | 환불 `FAILED`, `rejectRefund` 호출 (`revoked_at` 비움), `RefundRejected` 기록 |
| 응답 없음 | 해당 없음 | 환불 `UNKNOWN`. 조회해 확정할 때까지 읽기를 막는다 |

### 예치금으로 돌려줄 때의 순서

- 캐시를 먼저 돌려주고, 캐시 사용분이 다 돌아간 뒤 포인트를 돌려준다.
- 돌려줄 수 있는 양은 그 결제의 `USE` 이력에서 이미 남긴 `REFUND` 이력을 뺀 만큼이다.
- 예: 700원 회차 3개를 포인트 500, 캐시 1,600으로 빌리면 첫 환불은 캐시 700, 둘째는 캐시 700, 셋째는 캐시 200과 포인트 500이다.

### 환불 중 재대여

환불이 완료될 때까지 같은 회차를 다시 빌릴 수 없다.

| 환불 상태 | `revoked_at` | 주문 항목 | 읽기 | 재대여 |
|---|---|---|---|---|
| 없음 | null | `PAID` | 가능 | 거절 |
| `REQUESTED`, `UNKNOWN` | 채움 | `PAID` | 불가 | 거절 |
| `FAILED` | null로 되돌림 | `PAID` | 가능 | 거절 |
| `COMPLETED` | 채움 | `REFUNDED` | 불가 | 가능 |

대여 기간이 남은 회차를 기준으로 한 표다.

## 8. 잔액과 이용 내역 조회

본인의 `wallet` 잔액과 `wallet_history`를 보여 준다. 남의 지갑은 조회할 수 없다. API는 미정이다. (Q6)

## 9. 정산에 보내는 이벤트

상태를 바꾸는 트랜잭션에서 `outbox_event`에 쓰고, 릴레이가 Kafka로 발행한다. 최소 한 번 발행하므로 중복이 올 수 있다. 릴레이 방식은 미정이다. (Q22)

**정산은 매출 확정을 이벤트가 아니라 API 호출로 받는 것으로 시작할 계획이라 연동 방식을 맞춰야 한다. (Q27)**

| 이벤트 | 담는 값 | 보내는 때 |
|---|---|---|
| `PaymentConfirmed` | `paymentId`, 결제 승인 시각, 회차별 `orderItemId`·`creatorId`·`price` | 회차 결제 확정 (카드, 예치금) |
| `RefundRequested` | `refundId`, `paymentId`, `orderItemId`, `creatorId`, 발생 시각 | 카드 환불 요청 |
| `RefundRejected` | 위와 같음 | PG가 환불 거절 |
| `RefundCompleted` | 위와 같음 | 환불 완료 (카드, 예치금) |

- `creatorId`가 없으면 정산이 결제 전체를 보류한다. 다른 창작자의 지급까지 멈추지 않게 반드시 담는다.
- `orderItemId`, `creatorId`, `price`는 주문 메서드가 돌려준 값을 쓴다. 주문 테이블을 직접 읽지 않는다.
- 이름과 항목은 정산 담당과 확정해야 한다. (Q21) 환불 재요청과 예치금 환불은 정산 설계와 맞지 않는 곳이 있다. (Q4, Q5)

## 10. 주문 패키지와의 계약

의존 방향은 `payment → order` 하나다. 메서드가 하는 일은 [주문 spec.md의 7장](../order/spec.md#7-결제-패키지와의-계약)에 있다.

- 결제가 구현: `prepare`, `failIfReady`
- 결제가 호출: `confirmPaid`, `fail`, `startRefund`, `rejectRefund`, `completeRefund`

## 11. 게이트웨이

`/payments/**`와 `/orders/*/refunds/**`는 `order-service`로 간다. 지갑 조회용 경로는 아직 없다. (팀, 2026-12-28 확인)
