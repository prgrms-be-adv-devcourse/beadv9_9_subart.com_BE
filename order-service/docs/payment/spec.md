# 결제 구현 기준

기준일 2026-12-29. 결제, 충전, 환불이 지킬 규칙은 이 문서에만 적는다. 다른 문서는 여기로 링크한다.

| 문서 | 내용 |
|---|---|
| [erd.md](erd.md) | 테이블, 컬럼, 제약 |
| [usecases.md](usecases.md) | 흐름과 시퀀스 다이어그램. 처음 보는 사람은 여기부터 읽는다 |
| [주문 spec.md](../order/spec.md) | 주문의 규칙, `content-service`와의 계약 |
| [open-questions.md](../open-questions.md) | 아직 정하지 않은 것(Q번호)과 팀 확인 상태 |

**지금 상태:** 구현하지 않았고 테이블도 없다. **아직 이 문서만으로 구현할 수 없다.** API 경로, 요청과 응답 모양, 오류 코드, 인수 조건이 정해지지 않았다. (Q6) 정해지면 `api.md`를 만든다.

주문·결제 담당자끼리 정리한 안이며 결제 담당의 확인이 필요하다. `팀`은 팀 저장소의 코드나 규칙에서 온 것이다. 읽는 법은 [주문 spec.md](../order/spec.md#읽는-법)와 같다.

## 1. 범위

| 한다 | 하지 않는다 |
|---|---|
| 카드(PG)로 회차 결제, 예치금으로 회차 결제 | 카드와 예치금을 섞은 결제 |
| 캐시 충전과 보너스 포인트 지급 | 충전 환불 |
| 회차 단위 환불 | 환불 요청 접수와 결제 후 72시간 이내인지 확인 (주문 패키지), 운영자 환불 |
| 결제 만료와 결과를 모르는 결제의 확정 | PG 웹훅 수신. 승인 응답과 조회로 확정한다 |
| 잔액과 이용 내역 조회 | 포인트 만료, 출석·이벤트 지급 |
| 결제와 환불의 결과를 주문에 내부 이벤트로 알리기 | 다른 서비스에 보낼 이벤트 기록 (주문 패키지), 정산 처리, 이용권 관리 (주문 패키지) |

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
| → `REQUESTED` | 환불 요청. 열람을 멈추기 전에 저장한다 |
| `REQUESTED` → `FAILED` | `content-service`가 이미 읽었다고 답함 |
| `REQUESTED` → `COMPLETED` | 예치금 결제에서 열람을 멈추고 잔액을 복원함 |
| `REQUESTED` → `COMPLETED` / `FAILED` | 카드 결제에서 PG 부분 취소 성공 / 거절 |
| `REQUESTED` → `UNKNOWN` | PG 응답 없음 |
| `UNKNOWN` → `COMPLETED` / `FAILED` | PG에 조회한 결과 |

열람 정지를 기다리는 동안에도 `REQUESTED`다. 정지까지 끝났는지를 어떻게 구분해 저장할지는 미정이다. (Q31) `FAILED` 뒤의 재요청도 미정이다. (Q4)

## 3. 카드로 회차 결제

1. 주문이 만들어질 때 `READY` 결제가 함께 생긴다.
2. 독자가 PG 결제창에서 인증하고 승인을 요청한다.
3. 요청에 담긴 주문번호나 금액이 저장한 값과 다르면 PG를 부르지 않고 거절한다. 클라이언트가 보낸 금액은 위조될 수 있다.
4. `READY` → `APPROVING`으로 바꾸고 커밋한다. 0건이면 PG를 부르지 않는다.
5. PG에 승인을 요청한다. 트랜잭션 밖이다.
6. 결과를 반영한다.

| PG 결과 | 한 트랜잭션에서 하는 일 |
|---|---|
| 승인 | 결제 `CONFIRMED`, `PaymentConfirmedEvent` 발행. 주문이 받아 주문·항목 `PAID`, `ends_at` 기록, 이용권 생성, 장바구니 정리, 외부 이벤트 기록을 한다 |
| 거절 | 결제 `FAILED`, `PaymentFailedEvent` 발행. 주문이 받아 주문 `FAILED`, 항목 `CANCELED`로 바꾼다 |
| 응답 없음 | 결제 `UNKNOWN`. 주문은 `PENDING`으로 둔다 |

주문이 이미 `FAILED`면 주문 리스너가 `BusinessException`(`ORDER_STATUS_CONFLICT`)을 던져 결제까지 롤백한다. 다시 시도해도 결과가 같다. 그 뒤 승인된 돈을 어떻게 처리할지는 미정이다. (Q24)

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
6. `PaymentConfirmedEvent`를 발행한다. 주문이 받아 하는 일은 3장의 승인과 같다.

3~6 가운데 하나라도 실패하면 모두 롤백한다. 같은 주문을 카드와 예치금으로 동시에 내도 `READY`를 먼저 바꾼 쪽만 성공한다.

## 5. 캐시 충전

1. 클라이언트가 충전 화면마다 멱등키를 하나 만들어 보낸다.
2. 같은 키가 이미 있으면 기존 결제를 돌려준다. 금액이 다르면 거절한다.
3. `purpose = CHARGE`인 `READY` 결제를 만든다.
4. 승인 과정은 3장의 2~5와 같다.
5. 승인되면 한 트랜잭션에서 결제 `CONFIRMED`, `cash_balance`와 `point_balance` 증가, `CHARGE`·`REWARD` 이력을 반영한다.

- 보너스 포인트는 충전액의 5%다. 비율은 임의 값이고(Q19) 원 미만 처리는 미정이다. (Q7)
- 거절되면 잔액은 바뀌지 않는다. 응답이 없으면 `UNKNOWN`으로 두고 조회해 확정한다.
- 주문이 없고 매출도 아니므로 내부 이벤트를 발행하지 않는다.

## 6. 만료와 결과를 모르는 결제

| 남은 상태 | 처리 |
|---|---|
| `READY`, 만든 지 30분 경과 (Q18) | 결제 `FAILED`, `PaymentFailedEvent` 발행. 충전은 결제만 바꾼다 |
| `APPROVING`, `UNKNOWN` | 이미 청구됐을 수 있어 만료시키지 않는다. PG에 조회해 승인됐으면 3장의 승인 처리, 아니면 `FAILED` |

만료와 승인 요청이 겹치면 `READY`를 먼저 바꾼 쪽만 성공한다. 조회 주기와 `APPROVING`을 얼마나 기다린 뒤 조회할지는 미정이다. (Q18)

## 7. 회차 환불

조건: 결제 후 72시간 이내이고 한 번도 읽지 않은 회차. 72시간은 주문이, 읽었는지는 `content-service`가 확인한다. 회차 단위로 전액을 낸 곳으로 돌려준다. 대여 기간이 끝난 미열람 회차는 미정이다. (Q9)

**열람을 멈췄다는 답을 받은 뒤에만 돈을 돌려준다.** 이벤트로 멈추면 도착하기 전에 읽고 환불까지 받을 수 있어서 API로 부른다. API의 모양은 소설 쪽 초안이다. (Q30)

1. 주문이 독자의 환불 요청을 받아 환불할 수 있는 항목인지 확인하고 `requestRefund`를 호출한다. 여러 회차를 요청받으면 회차마다 한 번씩 호출한다. (Q40) 아래는 회차 하나의 절차다.
2. 환불을 `REQUESTED`로 저장하고 **커밋한다.** 먼저 저장해야 열람을 멈춘 뒤에 서버가 멈춰도 남은 환불을 찾아 이어 갈 수 있다.
3. 트랜잭션 밖에서 `content-service`에 열람 정지를 요청한다. 이용권은 `rentalEntitlementId`로 가리킨다.

| 정지 응답 | 처리 |
|---|---|
| 멈춤 | 4번으로 간다 |
| 이미 읽음 | 환불 `FAILED`. 돈은 움직이지 않는다. 멈춘 열람이 없으므로 내부 이벤트를 발행하지 않는다 |
| 응답 없음 | 멈췄을 수도 있다. 환불을 `REQUESTED`로 두고 같은 요청을 다시 보낸다. 돈은 움직이지 않는다. 주기와 한도는 미정이다 (Q31) |
| 열람 자격이 아직 없음 | `EntitlementGranted`가 처리되기 전이다. 처리는 미정이다 (Q34) |

4. 열람을 멈춘 뒤 돈을 돌려준다.

| | 예치금 결제 | 카드 결제 |
|---|---|---|
| 돌려주기 | 한 트랜잭션에서 잔액 복원, `REFUND` 이력, 환불 `COMPLETED`, `RefundCompletedEvent` 발행 | `RefundRequestedEvent`를 발행하고 커밋한 뒤, 트랜잭션 밖에서 PG에 부분 취소를 요청한다 |
| 성공 | 위에서 끝난다 | 한 트랜잭션에서 환불 `COMPLETED`, `RefundCompletedEvent` 발행 |
| 거절 | 해당 없음 | 한 트랜잭션에서 환불 `FAILED`, `RefundRejectedEvent` 발행. 주문이 기록한 `EntitlementRestored`로 `content-service`가 열람을 되돌린다 (Q35) |
| 응답 없음 | 해당 없음 | 환불 `UNKNOWN`. 조회해 확정할 때까지 열람은 멈춘 채로 둔다 |

주문은 이 내부 이벤트들을 받아 항목과 이용권을 바꾸고 외부 이벤트를 기록한다. `RefundRequestedEvent`는 열람 정지를 마쳤다고 저장하는 트랜잭션에서 발행한다. 그래야 정지를 다시 시도해도 두 번 나가지 않는다. 정지 완료를 저장하는 방법은 미정이다. (Q31)

### 예치금으로 돌려줄 때의 순서

- 캐시를 먼저 돌려주고, 캐시 사용분이 다 돌아간 뒤 포인트를 돌려준다.
- 돌려줄 수 있는 양은 그 결제의 `USE` 이력에서 이미 남긴 `REFUND` 이력을 뺀 만큼이다.
- 예: 700원 회차 3개를 포인트 500, 캐시 1,600으로 빌리면 첫 환불은 캐시 700, 둘째는 캐시 700, 셋째는 캐시 200과 포인트 500이다.

### 환불 중 재대여

환불이 완료될 때까지 같은 회차를 다시 빌릴 수 없다.

| 환불 상태 | 열람 (`content-service`) | 주문 항목 | 읽기 | 재대여 |
|---|---|---|---|---|
| 없음 | 유효 | `PAID` | 가능 | 거절 |
| `REQUESTED`, 정지 전 | 유효 | `PAID` | 가능. 읽으면 정지가 거절된다 | 거절 |
| `REQUESTED`, 정지 뒤와 `UNKNOWN` | 멈춤 | `PAID` | 불가 | 거절 |
| `FAILED` | 유효. PG 거절이면 되돌린다 | `PAID` | 가능. 되돌리는 이벤트가 처리될 때까지는 불가 | 거절 |
| `COMPLETED` | 회수됨. 이벤트가 처리될 때까지는 멈춤 | `REFUNDED` | 불가 | 가능 |

대여 기간이 남은 회차를 기준으로 한 표다.

## 8. 잔액과 이용 내역 조회

본인의 `wallet` 잔액과 `wallet_history`를 보여 준다. 남의 지갑은 조회할 수 없다. API는 미정이다. (Q6)

## 9. 다른 서비스에 보내는 이벤트

**기록은 주문이 한다.** 주문이 결제의 내부 이벤트를 받아 같은 트랜잭션에서 `outbox_event`에 쓰고, 릴레이가 Kafka로 발행한다. 여기의 이벤트는 모두 외부 이벤트다. 내부 이벤트와의 구분은 [주문 spec.md의 7장](../order/spec.md#7-결제-패키지와의-계약)에 있다. 최소 한 번 발행하므로 중복이 올 수 있다. 지금은 `PaymentConfirmed`와 `EntitlementGranted`를 저장하는 것까지 만들었고, 릴레이는 아직 없다. (Q22)

- **콘텐츠:** 이용권의 생성, 복원, 회수를 알린다. (Q32)
- **정산:** 매출 확정과 환불을 이벤트로 알린다. Kafka가 들어오기 전에 정산의 API를 따로 호출하지 않는다. (Q27)

토픽, 이벤트의 종류, 모든 이벤트가 쓰는 바깥 모양(`EventMessage`), 본문은 `common`의 `com.subart.common.event`에 있다. 고유 식별자, 순번, 발생 시각은 바깥 모양에 담고 아래 표의 나머지 값은 본문에 담는다. 받는 쪽은 식별자로 중복을 거른다. 콘텐츠와 정산은 필요한 값이 달라 이벤트를 따로 보낸다.

| 이벤트 | 담는 값 | 보내는 때 | 받는 쪽 |
|---|---|---|---|
| `PaymentConfirmed` | `paymentId`, `approvedAt`(결제 승인 시각), `items`(회차별 `orderItemId`·`creatorId`·`price`) | 회차 결제 확정 (카드, 예치금) | 정산 |
| `RefundRequested` | `refundId`, `paymentId`, `orderItemId`, `creatorId`(없을 수 있음), 발생 시각 | 카드 환불에서 열람을 멈춘 뒤 | 정산 |
| `RefundRejected` | 위와 같음 | PG가 환불 거절 | 정산 |
| `RefundCompleted` | 위와 같음 | 환불 완료 (카드, 예치금) | 정산 |
| `EntitlementGranted` | `rentalEntitlementId`, `memberId`, `unitId`, `startsAt`, `endsAt`, 순번 | 회차 결제 확정. 회차마다 하나 | 콘텐츠 |
| `EntitlementRestored` | `rentalEntitlementId`, 순번 | PG가 환불 거절 | 콘텐츠 |
| `EntitlementRevoked` | `rentalEntitlementId`, 회수 시각, 순번 | 환불 완료 (카드, 예치금) | 콘텐츠 |

- `PaymentConfirmed`에는 `creatorId`를 반드시 담는다. 정산이 배분받을 창작자를 이 값으로 정한다. 환불 이벤트에서는 정산이 `orderItemId`로 배분을 찾으므로 없어도 된다.
- `price`는 결제 수단과 상관없이 회차 가격 전액이다. 포인트로 낸 금액도 들어가고, 정산은 이 값을 배분 기준액으로 쓴다. (Q27)
- 이용권의 시작은 결제 승인 시각, 끝은 `endsAt`이다. `content-service`는 끝나는 시각을 다시 계산하지 않는다.
- 이벤트가 늦거나 순서가 바뀌어 올 수 있다. 콘텐츠는 이용권의 순번으로 오래된 이벤트를 버린다.
- `paymentId`, `refundId`, 결제 승인 시각과 환불의 발생 시각은 결제가 내부 이벤트로 넘기고, 나머지는 주문이 채운다.
- `PaymentConfirmed`의 본문은 아래와 같다. 식별자는 숫자(Long), 금액은 소수 둘째 자리까지의 숫자, 시각은 UTC 문자열이다. `common`의 `PaymentConfirmed` 레코드와 `PaymentConfirmedTest`가 이 형식을 지킨다.

  ```json
  {
    "paymentId": 501,
    "approvedAt": "2026-12-30T01:00:00Z",
    "items": [
      { "orderItemId": 901, "creatorId": 77, "price": 500.00 }
    ]
  }
  ```

- `PaymentConfirmed`에 `orderId`와 `memberId`는 담지 않는다. 정산의 배분과 환불 보류가 쓰지 않는다. 매출 유형(`revenueSourceType`)도 담지 않는다. MVP에서는 정산이 `RENTAL_SALE`로 채우고, 매출 종류가 늘어나면 정산이 항목 추가를 요청한다.
- 정산으로 가는 결제 확정과 환불 이벤트의 Kafka 키는 모두 `paymentId`로 한다. 같은 결제의 이벤트가 들어간 순서대로 읽힌다. 그래도 환불 이벤트가 먼저 와서 배분이 없으면 정산은 버리지 않고 다시 시도한다.

  ![환불 이벤트가 결제 확정 이벤트보다 먼저 올 때의 문제와 대책 두 가지](payment-event-order.png)

- `PaymentConfirmed`와 환불 이벤트의 항목, Kafka 키, 재시도는 [정산과 맞췄다](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/161#issuecomment-8207731981). (Q21) 예치금 환불은 `RefundCompleted`만 보내도 정산이 처리한다. (Q5) 거절된 환불을 다시 요청할 때는 이벤트 순서를 지키는 방법을 정해야 한다. (Q4)

## 10. 주문 패키지와의 계약

의존 방향은 `order → payment` 하나다. 결제는 주문의 클래스를 쓰지 않는다. 메서드와 내부 이벤트의 내용은 [주문 spec.md의 7장](../order/spec.md#7-결제-패키지와의-계약)에 있다.

- 결제가 제공: `PaymentFacade`의 `prepare`, `failIfReady`, `requestRefund`
- 결제가 발행: `PaymentConfirmedEvent`, `PaymentFailedEvent`, `RefundRequestedEvent`, `RefundCompletedEvent`, `RefundRejectedEvent`

`PaymentFacade`는 `com.subart.payment.application`에, 내부 이벤트 클래스는 그 아래 `event` 패키지에 둔다. 상태를 바꾸는 트랜잭션 안에서 발행하고, 주문 리스너의 예외를 잡아서 넘기지 않는다.

환불을 시작할 때의 열람 정지는 결제가 `content-service`의 API를 직접 부르고, 복원과 회수는 주문이 기록한 이벤트로 알린다. 기대하는 동작은 [주문 spec.md의 8장](../order/spec.md#8-content-service와의-계약)에 있다.

## 11. 게이트웨이

`/payments/**`와 `/orders/*/refunds/**`는 `order-service`로 간다. 환불 요청은 주문 패키지가 받는다. 지갑 조회용 경로는 아직 없다. (팀, 2026-12-28 확인)
