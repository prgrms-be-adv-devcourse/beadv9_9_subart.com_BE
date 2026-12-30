# 주문 구현 기준

기준일 2026-12-29. 주문이 지킬 규칙은 이 문서에만 적는다. 다른 문서는 여기로 링크한다.

| 문서 | 내용 |
|---|---|
| [erd.md](erd.md) | 테이블, 컬럼, 제약 |
| [api.md](api.md) | 요청, 응답, 오류 코드 |
| [usecases.md](usecases.md) | 전체 흐름과 시퀀스 다이어그램. 처음 보는 사람은 여기부터 읽는다 |
| [결제 spec.md](../payment/spec.md) | 결제, 충전, 환불의 규칙과 다른 서비스에 보내는 이벤트 |
| [open-questions.md](../open-questions.md) | 아직 정하지 않은 것(Q번호)과 팀 확인 상태 |

**지금 상태:** 장바구니, 주문 생성, 주문 조회 API가 있고 결제 결과를 주문에 반영한다. 회차 정보는 `content-service`에서 조회하고, 결제는 임시 구현을 쓴다. 외부 이벤트 저장과 환불은 없다. 테이블 목록과 회차 대여만 파는 것은 팀 확인을 마쳤고, 나머지 규칙은 주문·결제 담당자끼리 정리한 안이라 바뀔 수 있다.

## 읽는 법

구현하는 사람과 AI는 이 순서를 지킨다.

1. 이 폴더의 문서에 없는 규칙, 상태, 컬럼, API는 만들지 않는다. 필요하면 멈추고 묻는다.
2. "미정" 항목은 임의로 정하지 않는다. "임시"가 적힌 것만 그 방식으로 먼저 만든다.
3. 다른 서비스의 API와 필드는 실제 코드에서 확인한 것만 쓴다.
4. 문서끼리 다르면 멈추고 묻는다.

**대여 이용권의 원본은 주문이 관리한다.** `content-service`는 이벤트로 받은 사본으로 열람을 확인하고 첫 열람을 기록한다. 원본을 주문에 두는 것은 2026-12-28에 소설 담당과 합의했다. 이벤트와 API의 이름과 모양은 소설 쪽 초안([PR 88](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/88))을 따르며 바뀔 수 있다. 이용권 테이블과 생성, 조회 API, `outbox_event`와 릴레이는 소설 담당이 [이슈 91](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/91)에서 만든다.

규칙 끝의 표시는 두 가지다. **`제안`은** 구현 기준을 쓰면서 보탠 것이라 검토가 더 필요하다. **`팀`은** 팀 저장소의 코드나 규칙에서 온 것이다. 표시가 없으면 주문·결제 설계안의 내용이다.

## 1. 범위

| 한다 | 하지 않는다 |
|---|---|
| 장바구니 담기·조회·삭제 | 음악 트랙 소장, 구독 |
| 회차 하나 이상을 묶은 주문 생성 | 쿠폰, 할인, 배송 |
| 결제 결과를 받아 주문을 확정하거나 실패 처리 | 사용자가 직접 주문을 취소하는 API |
| 대여 이용권의 생성과 회수, 대여 중인 회차의 재주문 막기 | 본문을 보낼 때의 열람 확인, 환불 중 열람 정지 (`content-service`) |
| 환불 요청을 받아 환불할 수 있는 항목인지 확인하고(본인, 결제 확정, 결제 후 72시간 이내) 결제에 환불을 맡기기 | 열람 정지 요청, PG 연동, 지갑, 환불 처리, 만료 스케줄러 (결제 패키지) |
| 콘텐츠와 정산에 보낼 이벤트를 `outbox_event`에 기록 | 이벤트를 받은 뒤의 처리 (`content-service`, 정산) |
| 주문 한 건 조회와 주문 내역 (Q26) | 다음 화 바로 대여 (따로 검토한다) |
| | 첫 열람 기록 (`content-service`). 지금 읽을 수 있는 회차를 어디서 보여 줄지는 미정이다 (Q17) |
| | 운영자 환불. 중복 결제나 콘텐츠 하자여도 이미 읽은 회차는 환불하지 못한다 |

## 2. 용어

| 용어 | 코드 이름 | 쓰지 않는 이름 |
|---|---|---|
| 주문 | `Order` | Purchase |
| 주문 항목 | `OrderItem` | OrderLine, OrderDetail |
| 장바구니 항목 | `CartItem` | Basket |
| 대여 이용권 | `RentalEntitlement`. `content-service`의 사본은 열람 자격(`NovelReadingEligibility`)이다 | License, Ticket, Rental |
| 회차 | `Unit` | Episode, Chapter |
| 회원 | `Member` | User, Buyer |
| 창작자 | `Creator` | Author, Seller |

장바구니 묶음을 나타내는 `Cart` 엔터티는 만들지 않는다.

## 3. 상태 전이

표에 없는 전이는 거절한다.

### 주문과 주문 항목

| 사건 | 주문 | 항목 | 함께 일어나는 일 |
|---|---|---|---|
| 주문 생성 | → `PENDING` | → `PENDING` | 결제 `READY` 생성 |
| 결제 확정 | `PENDING` → `PAID` | `PENDING` → `PAID` | 이용권 생성, 항목의 `ends_at` 기록, 외부 이벤트 저장, 장바구니에서 해당 회차 삭제 |
| 결제 거절·만료 | `PENDING` → `FAILED` | `PENDING` → `CANCELED` | 장바구니는 그대로 둔다 |
| 겹치는 새 주문으로 교체 | `PENDING` → `FAILED` | `PENDING` → `CANCELED` | 결제 `READY` → `FAILED`에 성공할 때만 |
| 환불 완료 | `PAID` 유지 | `PAID` → `REFUNDED` | 해당 항목만 바꾸고 이용권을 회수한다(`revoked_at`) |

- `orders.status`는 결제 결과만 나타낸다. 일부 환불이면 `PAID`를 유지한다. 모든 항목이 환불돼도 `PAID`다. (제안)
- 결제가 `UNKNOWN`이면 주문은 `PENDING`에 머문다.

### 대여가 끝나는 시각

- 결제가 확정될 때 `order_item.ends_at` = 결제 확정 시각 + `duration_seconds`로 채운다. 그 전에는 비어 있다.
- 이용권의 `ends_at`과 이벤트에도 같은 값을 쓴다. `content-service`는 다시 계산하지 않는다. (제안)
- 한 번 채운 값은 환불해도 바꾸지 않는다. (제안)

환불 중에 열람을 멈추고 되돌리는 것과 첫 열람 기록은 `content-service`가 처리한다. 주문이 기대하는 동작은 [8장](#8-content-service와의-계약)에 있다.

## 4. 불변 조건

- **I1.** 주문에는 항목이 하나 이상 있고, 한 주문에 같은 회차가 두 번 들어가지 않는다. (제안) 회차는 최대 50개다. (Q13)
- **I2.** `total_amount`는 항목 `price`의 합과 같다.
- **I3.** `price`, `creator_id`, `duration_seconds`는 주문 시점 값이며 이후 바뀌지 않는다.
- **I4.** 클라이언트가 보낸 금액은 받지 않는다. 가격은 서버가 읽는다.
- **I5.** 회원·회차마다 `PENDING` 항목은 하나다.
- **I6.** 회원·회차에 `ends_at`이 남은 `PAID` 항목이 있으면 주문할 수 없다. 환불이 완료되기 전에는 항목이 `PAID`이므로 환불 처리 중에도 다시 빌리지 못한다.
- **I7.** 항목이 `PAID`나 `REFUNDED`면 `ends_at`이 있고, `PENDING`이나 `CANCELED`면 없다. DB의 CHECK도 이것을 막으므로 `PAID`로 바꾸는 UPDATE에서 `ends_at`을 함께 채운다.
- **I8.** 주문은 본인 것만 조회할 수 있다.
- **I9.** 금액은 `BigDecimal`이며 비교는 `compareTo`로 한다. (팀)
- **I10.** 이용권은 주문 항목마다 최대 하나다.

`Order`와 `OrderItem`은 한 애그리거트이고 루트는 `Order`다. 항목은 `Order`의 메서드로만 만들고 바꾼다. I1과 I2는 `Order.create`가 지킨다. `CartItem`과 `RentalEntitlement`는 각각 따로 애그리거트이며, 이용권은 주문 항목을 식별자로만 가리킨다.

다른 패키지(`com.subart.payment`)의 테이블과 저장소는 직접 쓰지 않는다.

## 5. 주문 생성 절차

동시 요청에서 중복 주문이 생기지 않으려면 순서가 중요하다.

1. **트랜잭션 밖:** 회차 정보를 조회한다. 조회하지 못하면 503으로 끝낸다. 없거나 팔지 않는 회차가 하나라도 있으면 전체를 거절한다.
2. **트랜잭션 시작.** 요청한 회차 가운데 내 `PENDING` 항목이 있는 주문을 찾는다.

   | 기존 주문 | 결제 상태 | 처리 |
   |---|---|---|
   | 회차 구성과 가격이 같다 | 무엇이든 | 기존 주문을 돌려주고 끝낸다 |
   | 구성이나 가격이 다르다 | `READY` | 기존 주문을 실패 처리하고 계속한다 |
   | 구성이나 가격이 다르다 | `APPROVING`·`UNKNOWN` | 거절한다 |

   가격까지 비교하는 것은 제안이다.

3. 주문과 항목을 `PENDING`으로 저장하고 **바로 flush한다.** 항목은 `unit_id` 순서로 넣는다.
4. **그다음에** I6을 확인한다. 대여 중인 항목이 있으면 예외를 던져 전부 롤백한다.
5. 결제 패키지에 `READY` 결제를 만들게 한다. 커밋한다.

순서를 지켜야 하는 이유:

- **저장 후 확인:** 먼저 확인하면, 확인과 저장 사이에 앞 결제가 확정된 경우를 놓친다. 먼저 저장하면 앞 트랜잭션이 끝날 때까지 유니크 인덱스에서 기다리고, 끝난 뒤의 조회에는 방금 확정된 항목이 보인다. PostgreSQL의 READ COMMITTED가 전제다.
- **실패 처리 후 flush:** Hibernate는 한 번의 flush에서 INSERT를 UPDATE보다 먼저 보낸다. 2번에서 기존 항목을 `CANCELED`로 바꾸고 flush하지 않으면 새 INSERT가 유니크에 걸린다.
- **정렬:** 두 요청이 같은 회차들을 다른 순서로 넣으면 교착이 생길 수 있다.

PostgreSQL 17에서 SQL로 재현했다(2026-12-27). 대여 중인지를 이용권 테이블로 확인하던 때의 결과이고, `order_item.ends_at`을 보는 방식과 앱 코드로는 확인하지 않았다.

| 상황 | 결과 |
|---|---|
| 앞 결제 확정 중에 저장 후 확인 | 새 대여가 보여 거절할 수 있다 |
| 앞 결제 확정 중에 확인 후 저장 | 대여를 놓치고 중복 `PENDING`이 생긴다 |
| 두 요청이 회차를 반대 순서로 저장 | 교착 오류 |
| 두 요청이 같은 순서로 저장 | 교착 없이 한쪽만 유니크 위반 |

3번에서 유니크 위반이 나면 트랜잭션이 이미 못 쓰게 된 상태다. 서버가 다시 시도하지 않고 `ORDER_PAYMENT_IN_PROGRESS`로 거절한다. 그래서 같은 주문이 동시에 두 번 오면 한쪽은 409를 받을 수 있다. 409를 받은 쪽이 같은 요청을 다시 보내면 먼저 만들어진 주문을 돌려받는다.

## 6. 장바구니와 조회 규칙

**장바구니**

- 같은 회차는 한 번만 담는다. 다시 담으면 거절한다.
- 담겨 있지 않은 회차를 빼도 성공으로 본다.
- 담아 두어도 가격은 고정되지 않는다. 가격은 주문할 때 서버가 읽는다.
- 대여 중이거나 무료이거나 없는 회차도 담긴다. 담을 때는 확인하지 않고 주문할 때 거절한다. (Q16, Q37)

**주문 내역**

- 실패하거나 환불한 항목도 상태와 함께 보인다.
- 항목마다 대여가 끝나는 시각을 함께 보여 준다. 환불 처리 중인지와 이미 읽었는지는 주문이 알지 못한다.

지금 읽을 수 있는 회차의 목록을 어디서 보여 줄지는 미정이다. 이용권의 원본은 주문에 있지만 환불 처리 중이라 멈춘 회차는 `content-service`가 안다. (Q17)

## 7. 결제 패키지와의 계약

주문과 결제는 같은 프로세스에서 실행된다. 의존은 `order → payment` 한 방향으로 둔다. 결제 패키지는 주문 패키지를 import하지 않는다. 이 방식은 주문 담당이 정했고 결제 담당의 확인이 필요하다. 이름은 모두 제안이다.

### 주문과 결제를 한 서비스에 두는 이유

결제 확정, 주문 `PAID`, 이용권 생성을 한 트랜잭션으로 커밋하기 위해서다.

독자가 돈을 냈는데 이용권 생성이 실패하는 경우에 필요하다. 한 트랜잭션이면 결제 확정도 함께 롤백돼, 결제는 확정인데 이용권이 없는 상태가 DB에 남지 않는다.

- **예치금 결제:** 잔액 차감까지 함께 롤백된다.
- **카드 결제:** PG 승인은 외부 호출이라 롤백되지 않는다. 결제를 다시 조회해 확정한다. ([결제 spec.md의 6장](../payment/spec.md#6-만료와-결과를-모르는-결제))

두 서비스로 나누면 한 트랜잭션으로 묶을 수 없어, 이 보장을 outbox와 멱등 처리로 대신해야 한다. 나중에 나눌 수 있도록 패키지 경계는 지킨다.

### 주문과 결제가 주고받는 방법

- **주문이 결제에 시킬 때:** 메서드를 직접 호출한다. 결과가 바로 필요하기 때문이다.
- **결제가 결과를 알릴 때:** Spring Event로 발행하고 주문이 받는다.

이 문서에서 **내부 이벤트**는 결제가 주문에 알리는 Spring Event이고 이름이 `Event`로 끝난다. **외부 이벤트**는 `outbox_event`를 거쳐 다른 서비스로 가는 이벤트다.

**결제가 제공하고 주문이 호출 (`PaymentFacade`)**

| 메서드 | 하는 일 | 트랜잭션 |
|---|---|---|
| `prepare(orderId, memberId, amount)` | `READY` 결제를 만든다 | 주문 생성 트랜잭션에 참여한다 |
| `failIfReady(orderId)` | `READY` → `FAILED`. 바꿨으면 `true`, 이미 다른 상태면 `false`. 주문이 스스로 실패 처리하므로 내부 이벤트를 발행하지 않는다 | 주문 생성 트랜잭션에 참여한다 |
| `requestRefund(orderId, orderItemId, rentalEntitlementId, memberId, amount)` | 환불을 시작하고 `refundId`와 상태를 돌려준다. `amount`는 항목의 `price`다. `rentalEntitlementId`는 열람을 멈출 때 쓴다 | 트랜잭션 없이 호출한다. 결제가 안에서 나눠 커밋한다 |

**결제가 발행하고 주문이 받음 (내부 이벤트)**

| 내부 이벤트 | 담는 값 | 발행하는 때 | 주문이 하는 일 |
|---|---|---|---|
| `PaymentConfirmedEvent` | `paymentId`, `orderId`, `approvedAt` | 회차 결제 `CONFIRMED` | 주문·항목 `PAID`, 같은 UPDATE에서 `ends_at` 기록, 이용권 생성, 장바구니 정리, `PaymentConfirmed`와 회차마다 `EntitlementGranted` 기록 |
| `PaymentFailedEvent` | `paymentId`, `orderId` | 회차 결제 거절·만료 | 주문 `FAILED`, 항목 `CANCELED` |
| `RefundRequestedEvent` | `refundId`, `paymentId`, `orderItemId`, `occurredAt` | 카드 환불에서 열람을 멈춘 뒤, PG를 부르기 전 | `RefundRequested` 기록 |
| `RefundCompletedEvent` | 위와 같음 | 환불 `COMPLETED` | 항목 `REFUNDED`, 이용권 회수, `RefundCompleted`와 `EntitlementRevoked` 기록 |
| `RefundRejectedEvent` | 위와 같음 | PG가 환불 거절 | 항목과 이용권은 그대로 두고 `RefundRejected`와 `EntitlementRestored` 기록 |

- **함께 커밋한다:** 주문은 동기 `@EventListener`로 받아 결제의 트랜잭션에 참여한다. 리스너에서 예외가 나면 결제까지 롤백한다. `@Async`와 `@TransactionalEventListener(AFTER_COMMIT)`는 쓰지 않는다. 돈만 빠지고 주문이 `PENDING`으로 남을 수 있다.
- **트랜잭션이 꼭 있어야 한다:** 리스너에 `@Transactional(propagation = MANDATORY)`를 붙인다. 결제가 트랜잭션 밖에서 발행하면 예외가 난다.
- **다시 받으면:** 이미 그 상태로 바뀌어 있으면 아무것도 하지 않고 외부 이벤트도 다시 쓰지 않는다.
- **맞지 않는 상태면:** `FAILED` 주문에 확정이 오거나 `PAID` 주문에 실패가 오면 예외로 롤백한다. 앞의 경우는 돈은 나갔는데 주문이 없는 상태라 조용히 넘기지 않는다. 그 뒤 처리는 미정이다. (Q24)

### 같은 트랜잭션에 둘지 나눌지 정하는 기준

실패하면 결제 확정도 취소해야 하는 처리는 같은 트랜잭션에 둔다. 나중에 다시 해도 되는 처리는 `outbox_event`에 기록만 하고 커밋한 뒤에 보낸다.

| 나누는 방법 | 결제가 확정될 때 하는 일 |
|---|---|
| 같은 트랜잭션 | 주문·항목 `PAID`, 이용권 생성, `outbox_event` 기록(아직 구현 전) |
| `outbox_event`로 나눔 | `content-service`의 열람 자격 생성, 정산의 배분. 알림은 아직 설계에 없으며, 보내게 되면 여기에 둔다 |

장바구니 정리는 지금 같은 트랜잭션에서 한다. 정산이나 알림을 `@EventListener`로 붙이면 그쪽이 실패할 때 결제 확정까지 롤백된다.

### 외부 이벤트 기록과 환불 요청

**외부 이벤트는 모두 주문이 기록한다.** 콘텐츠와 정산에 필요한 이용권과 `unitId`, `creatorId`, `price`가 주문에 있기 때문이다. 결제가 가진 값은 내부 이벤트로 받는다. 이벤트 항목은 [결제 spec.md의 9장](../payment/spec.md#9-다른-서비스에-보내는-이벤트)을 따른다.

**환불 요청은 주문이 받는다.** 한 번에 여러 회차를 받을 수 있고, 회차마다 확인해 `requestRefund`를 한 번씩 호출한다. (Q40) 일부만 환불할 수 있을 때의 처리는 미정이다. (Q41) 본인 항목이 아니거나, `PAID`가 아니거나, 결제 후 72시간이 지났으면 거절하고, 아니면 `requestRefund`를 호출한다. 읽었는지는 주문도 결제도 모른다. 그래서 결제는 `content-service`가 열람을 멈췄다고 답한 뒤에만 돈을 돌려준다.

## 8. content-service와의 계약

이용권의 원본은 주문이고 `content-service`는 사본을 갖는다. 원본의 위치는 합의했고, 이름과 모양은 소설 쪽 초안([PR 88](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/88))이라 구현하기 전에 맞춘다. (Q30~Q35)

| 때 | 방법 | 기대하는 동작 |
|---|---|---|
| 결제 확정 | `EntitlementGranted` 이벤트 | 이용권마다 열람 자격을 하나 만든다. 같은 이벤트가 다시 와도 하나만 남긴다 |
| 환불 시작 | `POST /internal/contents/rentals/{rentalEntitlementId}/suspend`를 부르고 응답을 기다린다 | 본문을 보낸 적이 없으면 열람을 멈추고 성공을 돌려준다. 보냈으면 거절한다. 같은 요청이 다시 오면 같은 결과를 돌려준다 |
| 환불 거절 | `EntitlementRestored` 이벤트 | 멈춘 열람을 되돌린다 |
| 환불 완료 | `EntitlementRevoked` 이벤트 | 열람 자격을 회수한다 |
| 유효한 사본이 없을 때 | `content-service`가 `GET /internal/orders/rentals?memberId&unitId`를 부른다 | 주문이 유효한 이용권을 돌려준다. 없으면 200과 `null`로 답한다 |

- **환불 시작만 API로 부르는 이유:** 이벤트로 멈추면 도착하기 전에 읽고 환불까지 받을 수 있다. 멈췄다는 답을 받은 뒤에만 돈을 돌려준다.
- **첫 열람과 정지가 겹칠 때:** `content-service`가 같은 행을 잠가 한쪽만 성공하게 한다.
- **첫 열람의 원본은 `content-service`에 있다:** 환불할 수 있는지는 열람 정지 API의 답으로만 정한다. 주문의 `first_read_at`은 `content-service`가 이벤트로 알린 시각의 사본이고, 주문 내역에 "환불 불가"를 보여 주는 데만 쓴다. [이슈 91](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/91)의 계획을 따른다.
- **순번:** 이벤트와 이용권 조회의 답에 이용권마다 커지는 순번을 담는다. `content-service`는 가진 순번보다 작거나 같은 이벤트를 버린다. 그래야 늦게 온 `EntitlementGranted`가 회수한 이용권을 되살리지 않는다.
- **결제 직후의 틈:** 이벤트가 처리되기 전에는 `content-service`가 위의 조회로 한 번 묻는다. 답이 없을 때 독자에게 보여 줄 것은 미정이다. (Q33)
- **열람 규칙:** 이용권이 없거나, 기간이 끝났거나, 멈췄거나, 회수됐으면 열 수 없다. 이미 읽은 회차는 기간 안이면 다시 열 수 있다. 무료 회차는 이용권 없이 연다. 이 규칙의 확인은 `content-service`가 맡는다.

이벤트는 주문이 기록하고, 열람 정지 API의 호출과 재시도는 결제 패키지가 한다. 절차는 [결제 spec.md의 7장](../payment/spec.md#7-회차-환불)에 있다.

## 9. 외부에서 받는 값

| 필요한 값 | 지금 상태 | 임시 |
|---|---|---|
| 회원 식별자 | 로그인 헤더가 정해지지 않았다 (이슈 39, Q14) | `memberId` 헤더(숫자). 음악의 `creatorId`와 같은 방식이며 개발 단계에서만 쓴다 |
| 회차의 판매 여부, 창작자, 가격, 대여 시간 | 가격은 `content-service`가 회차 정보와 함께 갖는다 (Q29). 조회 API는 [이슈 117](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/117)에서 만든다. 대여 시간의 값은 미정이다 (Q10) | 없음. `ContentUnitReader`가 `GET /internal/contents/units`을 부른다 |

`UnitReader`가 돌려주는 값: `unitId`, `creatorId`, `price`, `durationSeconds`, `onSale`. 무료 회차는 `onSale = false`로 본다. (제안)

`content-service`의 응답은 아래 약속을 지켜야 한다. 어긴 응답이 오거나 응답이 없으면 주문을 만들지 않고 503 `UNIT_LOOKUP_FAILED`로 답한다. (제안, [이슈 117](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/117), Q39)

| 항목 | 약속 |
|---|---|
| `unitId` | 요청한 회차만, 한 번씩만 답한다 |
| `onSale` | 공개됐고, 유료이고, 가격이 있을 때만 `true`다 |
| `price`, `creatorId` | `onSale = true`면 반드시 있다. `price`는 0보다 크다 |
| `durationSeconds` | 초 단위다. `onSale = true`면 0보다 크다. 72시간은 259200이다 |
| 없는 회차 | 결과에서 뺀다. 주문은 `UNIT_NOT_FOR_SALE`로 거절한다 |
| 일부를 조회하지 못함 | 빼지 않고 요청 전체를 오류로 답한다 |

가격은 회차마다 다를 수 있고, 대여 시간은 모든 회차가 같다. 대여 시간도 나중에 바뀔 수 있으므로 `order_item`에 주문 시점 값을 남긴다.

## 10. 인수 조건

그대로 테스트로 옮긴다. 따로 적지 않으면 회차 가격은 700원, 대여 시간은 72시간(259,200초)으로 둔다. 둘 다 테스트용 값이며 정해진 것이 아니다.

**주문 생성**

- **A1.** 회차 2개를 주문하면 주문 `PENDING`, 항목 2개 `PENDING`, `total_amount` 1,400원이다.
- **A2.** 주문 뒤 회차 가격이 1,000원으로 바뀌어도 항목 `price`는 700원이다.
- **A3.** 같은 회차를 동시에 20번 주문하면 `PENDING` 항목은 1개다. 성공한 응답의 `orderId`는 모두 같고, 나머지는 409 `ORDER_PAYMENT_IN_PROGRESS`다. 그 뒤에 다시 주문하면 같은 주문을 돌려받는다.
- **A4.** {2화, 3화}와 {3화, 2화}를 동시에 주문해도 교착이 없고 결과는 A3과 같다.
- **A5.** {2화} 주문이 `READY`일 때 {2화, 3화}를 주문하면 기존 주문은 `FAILED`, 항목은 `CANCELED`이고 새 주문이 생긴다.
- **A6.** A5에서 기존 결제가 `APPROVING`이면 409 `ORDER_PAYMENT_IN_PROGRESS`이고 기존 주문은 그대로다.
- **A7.** 대여 중인 회차가 섞이면 409이고 주문이 남지 않는다.
- **A8.** 팔지 않는 회차가 하나라도 있으면 409이고 주문이 남지 않는다.

**결제 결과**

- **B1.** `PaymentConfirmedEvent`를 받으면 주문·항목 `PAID`, 항목마다 `ends_at`은 `approvedAt` + 72시간이다. 이용권이 항목 수만큼 생기고, 외부 이벤트는 `PaymentConfirmed` 하나와 회차마다 `EntitlementGranted` 하나가 저장된다. 장바구니에서 그 회차만 사라진다. `PaymentConfirmed`에는 항목마다 `creatorId`와 `price` 700원이 있다.
- **B2.** 같은 `PaymentConfirmedEvent`를 두 번 받아도 `ends_at`, 이용권 수, 저장된 외부 이벤트 수가 바뀌지 않는다.
- **B3.** `PaymentFailedEvent`를 받으면 주문 `FAILED`, 항목 `CANCELED`이고 같은 회차를 다시 주문할 수 있다. 장바구니는 그대로다.
- **B4.** `FAILED` 주문에 `PaymentConfirmedEvent`가 오면 예외가 나고 외부 이벤트가 저장되지 않는다. 결제도 `CONFIRMED`로 남지 않는다.
- **B5.** 결제 확정이 커밋되기 직전에 같은 회차를 주문하면 409이고 `PENDING` 항목이 남지 않는다.
- **B6.** 트랜잭션 밖에서 내부 이벤트를 발행하면 예외가 난다.

**환불**

`content-service`는 가짜 구현으로 두고 응답을 바꿔 가며 확인한다.

- **C1.** 환불 처리 중이면 다시 주문할 수 없다.
- **C2.** 환불이 거절되면 항목은 `PAID`이고 다시 주문할 수 없다. 이용권은 그대로이고 `EntitlementRestored`가 저장된다.
- **C3.** 환불이 완료되면 항목 `REFUNDED`, 주문 `PAID`, 이용권은 회수된 상태이고 `EntitlementRevoked`가 저장된다. 대여 기간이 남아 있어도 다시 주문할 수 있다.
- **C4.** `content-service`가 이미 읽었다고 답하면 환불이 거절되고 돈이 움직이지 않는다. 외부 이벤트도 저장되지 않는다.
- **C5.** `content-service`가 답하지 않으면 돈이 움직이지 않는다. 같은 요청을 다시 보내 성공하면 환불은 한 번만 일어난다.
- **C6.** 결제 후 72시간이 지난 항목은 `content-service`를 부르지 않고 거절한다.

첫 열람과 열람 정지를 동시에 불렀을 때 하나만 성공하는지는 `content-service`에서 확인한다.

**조회와 장바구니**

- **D1.** 남의 주문을 조회하면 404 `ORDER_NOT_FOUND`다.
- **D2.** 같은 회차를 두 번 담으면 409 `CART_ITEM_DUPLICATED`이고 항목은 1개다.

B1과 B4는 주문과 결제를 함께 띄운 통합 테스트로도 확인한다. 리스너가 빠져도 컴파일 오류나 예외가 없기 때문이다. A3, A4, B5는 Testcontainers의 PostgreSQL로 확인한다. H2나 가짜 저장소로는 부분 유니크와 잠금 대기를 확인할 수 없다.

## 11. 구현 순서

단계마다 PR 하나로 올리고 `./gradlew build`가 통과해야 다음으로 간다. 3단계 전에 `PaymentFacade` 인터페이스와 내부 이벤트 클래스만 PR 하나로 먼저 합친다. 그 뒤에는 주문과 결제가 서로의 구현을 기다리지 않고 개발할 수 있다.

| 단계 | 내용 | 끝났다고 보는 기준 | 상태 |
|---|---|---|---|
| 1 | Flyway 테이블, 엔터티와 상태 전이 | 매핑 `validate` 통과, 3장의 전이 단위 테스트 | 완료 |
| 2 | 장바구니 API | D2 | 완료 |
| 3 | 주문 생성 (`PaymentFacade`는 임시 구현) | A1~A8 | 완료. `PaymentFacade`는 임시 구현이다 |
| 4 | 결제 확정·실패 리스너, 이용권 생성, 외부 이벤트 저장 | B1~B6 | 리스너와 이용권 생성은 완료. 같은 트랜잭션에서 `EntitlementService.grant(paidItems, paidAt)`를 부른다. 외부 이벤트 저장이 남아 B1, B2, B4에서 외부 이벤트 부분은 아직 확인하지 않았다. `outbox_event`와 `EntitlementGranted`는 [이슈 91](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/91)에서 만들고, `PaymentConfirmed`는 그 뒤에 리스너에서 저장한다 |
| 5 | 주문 조회 API | D1 | 완료. 목록 응답의 모양은 초안이다 (Q12) |
| 6 | 환불 요청 접수, 환불 결과 리스너 | C1~C6 | `content-service`의 열람 정지 API가 먼저 정해져야 한다 (Q30) |

회차 정보는 `ContentUnitReader`가 `content-service`에서 조회한다. 대여 시간의 값(Q10)이 바뀌어도 주문 코드는 바뀌지 않는다.
