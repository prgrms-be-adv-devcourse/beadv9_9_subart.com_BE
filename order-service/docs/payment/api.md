# 결제 API

기준일 2026-12-30. 규칙은 [spec.md](spec.md)에, 미정(Q번호)은 [open-questions.md](../open-questions.md)에 있다.

**이 문서는 지갑 조회의 경로를 빼면 모두 제안이다. 아직 정해지지 않았고 구현도 없다.** 결제·충전·환불·지갑의 API와 오류 코드는 Q6으로 남아 있다. 결제 담당이 확인하기 전에는 이 문서만 보고 구현하지 않는다.

- **정한 것:** 지갑 조회의 경로는 `/me/wallet`이다. 2026-12-30에 정했다. 그 아래의 `/histories`와 응답의 모양은 아직 제안이다.
- **이 문서가 새로 제안하는 것:** `/me/wallet`을 뺀 경로, 요청과 응답의 필드, 상태 코드, 이 문서에 처음 나오는 오류 코드. 하나하나에 `제안`을 붙이지 않는다.
- **이미 문서에 있는 것:** 상태값, 상태 전이, 처리 순서, 금액 규칙. spec.md와 erd.md에서 왔고 해당하는 장을 링크한다. 이것도 주문·결제 담당자끼리 정리한 안이라 결제 담당의 확인이 남았다.
- **`팀`:** 팀 저장소의 코드나 규칙에서 온 것이다.
- **`제안`:** spec.md에 없는 동작을 이 문서가 보탠 것이다.

## 구현 상태

| API | 하는 일 | 성공 | 맡는 패키지 | 상태 |
|---|---|---|---|---|
| [`GET /payments/orders/{orderId}`](#주문의-결제-조회-get-paymentsordersorderid) | 주문의 결제 조회 | 200 | 결제 | 제안, 미구현 |
| [`GET /payments/{paymentId}`](#결제-조회-get-paymentspaymentid) | 결제 한 건 조회 | 200 | 결제 | 제안, 미구현 |
| [`POST /payments/confirm`](#카드-결제-승인-post-paymentsconfirm) | 카드 결제 승인 (회차 결제, 충전) | 200, 202 | 결제 | 제안, 미구현 |
| [`POST /payments/orders/{orderId}/deposit`](#예치금-결제-post-paymentsordersorderiddeposit) | 예치금으로 회차 결제 | 200 | 결제 | 제안, 미구현 |
| [`POST /payments/charges`](#캐시-충전-요청-post-paymentscharges) | 캐시 충전 요청 | 201, 200 | 결제 | 제안, 미구현 |
| [`GET /me/wallet`](#잔액-조회-get-mewallet) | 캐시와 포인트 잔액 조회 | 200 | 결제 | 경로 확정, 응답은 제안. 미구현이고 게이트웨이 라우트도 없다 |
| [`GET /me/wallet/histories`](#이용-내역-조회-get-mewallethistories) | 잔액이 바뀐 내역 조회 | 200 | 결제 | `/me/wallet`까지 확정, `/histories`와 응답은 제안. 미구현이고 게이트웨이 라우트도 없다 |
| [`POST /orders/{orderId}/refunds`](#회차-환불-요청-post-ordersorderidrefunds) | 회차 환불 요청 | 200 | **주문** | 제안, 미구현 |
| [`GET /orders/{orderId}/refunds`](#환불-조회-get-ordersorderidrefunds) | 주문의 환불 조회 | 200 | 결제 | 제안, 미구현 |

지금 코드에는 `PaymentFacade` 인터페이스와 내부 이벤트 클래스만 있다. `PaymentController`, `RefundController`, `WalletController`는 비어 있고 결제 테이블도 없다. API를 추가하거나 바꾸는 PR에서 이 표도 함께 고친다.

회차 환불 요청은 [주문 api.md](../order/api.md)에서 주문의 API로 제안했다. 두 패키지가 함께 정해야 해서 우선 여기에 적었고, 정해지면 주문 api.md로 옮긴다.

이 문서에 없는 것:

- **인수 조건:** 주문처럼 [spec.md](spec.md)에 둔다. 아직 없다. (Q6)
- **PG 웹훅:** 받지 않는다. 승인 응답과 조회로 확정한다. ([범위](spec.md#1-범위))
- **만료와 결과 확인:** 시스템이 처리하므로 API가 없다. ([만료와 결과를 모르는 결제](spec.md#6-만료와-결과를-모르는-결제))
- **충전 환불, 카드와 예치금을 섞은 결제, 운영자 환불:** 범위 밖이다.

## 화면에서 부르는 순서

| 하려는 일 | 순서 |
|---|---|
| 카드로 회차 결제 | `POST /orders` → `GET /payments/orders/{orderId}`로 `pgOrderId`와 금액을 받음 → PG 결제창에서 인증 → `POST /payments/confirm` |
| 예치금으로 회차 결제 | `POST /orders` → `GET /me/wallet`으로 잔액을 보여 줌 → `POST /payments/orders/{orderId}/deposit` |
| 캐시 충전 | `POST /payments/charges`로 `pgOrderId`를 받음 → PG 결제창에서 인증 → `POST /payments/confirm` |
| 승인 결과를 바로 알 수 없음 (202) | `GET /payments/{paymentId}`를 다시 불러 `CONFIRMED`나 `FAILED`가 되는지 본다 |
| 회차 환불 | `POST /orders/{orderId}/refunds` → 끝나지 않은 회차가 있으면 `GET /orders/{orderId}/refunds` |

## 공통

[주문 API의 공통](../order/api.md#공통)과 같다.

- 회원은 임시로 `memberId` 헤더(UUID)로 받는다. 없으면 401 `LOGIN_REQUIRED`, UUID 형식이 아니면 400 `BAD_REQUEST`다. 모든 API에 해당하므로 아래에서는 되풀이하지 않는다. (Q14)
- 성공 응답은 감싸지 않는다. 오류는 `common`의 Problem Details이고 분기는 `code`로 한다. (팀)
- 시각은 UTC의 ISO 8601 문자열, 금액은 원 단위 숫자다.
- 본문이 JSON이 아니거나 UUID, 숫자, 상태값의 형식이 틀리면 400 `BAD_REQUEST`다. (팀)
- 남의 결제나 주문은 없는 것과 똑같이 404로 답한다. 주문 조회와 같은 방식이다.
- PG가 발급한 `paymentKey`는 어떤 응답에도 넣지 않는다. 저장할 때의 암호화 방식은 미정이다. (Q8)

PG는 토스페이먼츠를 쓸 예정이고 아직 확정은 아니다. 요청의 모양은 [토스페이먼츠의 승인 API](https://docs.tosspayments.com/en/api-guide)를 기준으로 잡았다. 승인에 `paymentKey`, `orderId`, `amount`를 받는데, `payment` 테이블의 `payment_key`, `pg_order_id`, `amount`와 짝이 맞는다. 다른 PG를 쓰면 승인 요청의 본문을 다시 본다.

## 결제 응답

결제 조회, 승인, 예치금 결제, 충전 요청이 함께 쓴다.

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `paymentId` | UUID | 불가 | 결제 식별자 |
| `purpose` | 문자열 | 불가 | `UNIT` 회차 결제, `CHARGE` 캐시 충전 |
| `method` | 문자열 | 가능 | `PG` 카드, `DEPOSIT` 예치금. 결제를 시작하기 전에는 `null` |
| `orderId` | UUID | 가능 | 주문. 충전이면 `null` |
| `pgOrderId` | 문자열 | 가능 | PG 결제창에 넘기는 번호. `orderId`나 `orderNo`와 다른 값이다. 예치금으로 결제했으면 `null` |
| `amount` | 숫자 | 불가 | 결제 금액. PG 결제창에 이 값을 넘긴다 |
| `status` | 문자열 | 불가 | 결제 상태. 아래 표 |
| `approvedAt` | 문자열 | 가능 | 승인 시각. 확정 전에는 `null`. 정산이 매출의 달을 정하는 값이다 ([정산과의 연결](#정산과의-연결)) |
| `createdAt` | 문자열 | 불가 | 결제를 만든 시각 |

| `status` | 뜻 | 화면이 할 일 |
|---|---|---|
| `READY` | 결제 시작 전 | 결제를 진행한다 |
| `APPROVING` | PG 승인 요청 중 | 잠시 뒤 다시 조회한다 |
| `UNKNOWN` | PG가 답하지 않아 결과를 확인하는 중 | 잠시 뒤 다시 조회한다. 다시 결제하게 하지 않는다 |
| `CONFIRMED` | 확정 | 완료를 보여 준다 |
| `FAILED` | 거절, 만료, 새 주문으로 교체 | 회차 결제는 주문부터, 충전은 충전 요청부터 다시 한다 |

- 실패한 이유는 넣지 않는다. 이유를 코드 값으로 저장할지가 미정이다. (Q25)
- `pgOrderId`는 `READY` 결제를 만들 때 함께 만들고, 예치금으로 확정할 때 비운다. (제안) 결제 수단을 고르기 전에 조회 API로 내려 줘야 하고, erd.md에서는 예치금 결제의 `pg_order_id`가 비어 있기 때문이다.

상태가 바뀌는 조건: [상태 전이](spec.md#2-상태-전이)

## 주문의 결제 조회: `GET /payments/orders/{orderId}`

주문에 붙은 결제를 돌려준다. 주문 응답에는 결제 정보가 없어서 PG 결제창을 열기 전에 부른다.

**경로 변수:** `orderId`(UUID). 한 주문에 결제는 하나다.

**성공 응답:** 200. 본문은 [결제 응답](#결제-응답)이다.

```json
{
  "paymentId": "0193f2b1-2b3c-7d4e-8f50-1a2b3c4d5e6f",
  "purpose": "UNIT",
  "method": null,
  "orderId": "0193f2b1-1a2b-7c3d-8e4f-5a6b7c8d9e0f",
  "pgOrderId": "0193f2b1-2b3d-7e5f-9061-2b3c4d5e6f70",
  "amount": 1400.00,
  "status": "READY",
  "approvedAt": null,
  "createdAt": "2026-12-28T07:00:00Z"
}
```

**오류 응답**

| 상태 | `code` | 언제 |
|---|---|---|
| 404 | `PAYMENT_NOT_FOUND` | 그 주문의 결제가 없거나 내 것이 아니다 |

## 결제 조회: `GET /payments/{paymentId}`

결제 한 건을 돌려준다. 승인 결과를 바로 알 수 없을 때(202) 다시 확인하는 데 쓴다. 충전도 이 API로 확인한다. 이 API는 PG를 부르지 않고 저장된 상태만 돌려준다.

**경로 변수:** `paymentId`(UUID)

**성공 응답:** 200. 본문은 [결제 응답](#결제-응답)이다.

**오류 응답**

| 상태 | `code` | 언제 |
|---|---|---|
| 404 | `PAYMENT_NOT_FOUND` | 결제가 없거나 내 결제가 아니다 |

## 카드 결제 승인: `POST /payments/confirm`

PG 결제창에서 인증을 마친 뒤 부른다. 서버가 PG에 승인을 요청하고 결과를 반영한다. 회차 결제와 충전이 함께 쓴다.

규칙: [카드로 회차 결제](spec.md#3-카드로-회차-결제), [캐시 충전](spec.md#5-캐시-충전)

**요청 본문**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `paymentKey` | 문자열 | 필수 | PG가 발급한 거래 ID. 최대 200자 |
| `pgOrderId` | 문자열 | 필수 | 결제창에 넘겼던 번호. 토스페이먼츠는 `orderId`라는 이름으로 돌려준다 |
| `amount` | 숫자 | 필수 | 결제창이 돌려준 금액. 0보다 크고 소수 둘째 자리까지. 저장한 금액과 비교하는 데만 쓴다 |

```json
{
  "paymentKey": "tgen_20261228160500abcd1",
  "pgOrderId": "0193f2b1-2b3d-7e5f-9061-2b3c4d5e6f70",
  "amount": 1400
}
```

`paymentId`를 받지 않는 이유: 결제창에서 돌아온 화면이 가진 값은 위의 세 가지뿐이고, `pgOrderId`가 유니크라 결제를 찾을 수 있다.

**성공 응답**

| 상태 | 언제 |
|---|---|
| 200 | 승인됐다. `status`는 `CONFIRMED`다 |
| 202 | 아직 결과를 모른다. `status`는 `APPROVING`이나 `UNKNOWN`이다. [결제 조회](#결제-조회-get-paymentspaymentid)로 다시 확인한다 |

본문은 두 경우 모두 [결제 응답](#결제-응답)이다. 결과를 모를 때 200으로 답하면 화면이 결제가 끝난 것으로 잘못 볼 수 있어 202로 나눴다.

```json
{
  "paymentId": "0193f2b1-2b3c-7d4e-8f50-1a2b3c4d5e6f",
  "purpose": "UNIT",
  "method": "PG",
  "orderId": "0193f2b1-1a2b-7c3d-8e4f-5a6b7c8d9e0f",
  "pgOrderId": "0193f2b1-2b3d-7e5f-9061-2b3c4d5e6f70",
  "amount": 1400.00,
  "status": "CONFIRMED",
  "approvedAt": "2026-12-28T07:05:00Z",
  "createdAt": "2026-12-28T07:00:00Z"
}
```

**오류 응답**

| 상태 | `code` | 언제 | 결제 상태 |
|---|---|---|---|
| 400 | `VALIDATION_FAILED` | 필수 값이 없거나 `amount`가 규칙에 맞지 않는다 | 그대로 |
| 400 | `PAYMENT_AMOUNT_MISMATCH` | `amount`가 저장한 금액과 다르다. PG를 부르지 않는다 | `READY` 그대로 (제안) |
| 404 | `PAYMENT_NOT_FOUND` | 그 `pgOrderId`의 결제가 없거나 내 결제가 아니다. PG를 부르지 않는다 | |
| 409 | `PAYMENT_NOT_PAYABLE` | 결제할 수 없는 상태다. 만료됐거나, 새 주문으로 교체됐거나, 앞서 거절됐거나, 예치금이나 다른 `paymentKey`로 이미 처리됐거나 처리하는 중이다. PG를 부르지 않는다 | 그대로 |
| 409 | `PAYMENT_DECLINED` | PG가 승인을 거절했다 | `FAILED` |

```json
{
  "detail": "결제가 승인되지 않았습니다. 다시 주문해 주세요.",
  "instance": "/payments/confirm",
  "status": 409,
  "title": "Conflict",
  "code": "PAYMENT_DECLINED"
}
```

- 거절되면 주문은 `FAILED`가 된다. 다시 결제하려면 `POST /orders`부터 한다.
- `PAYMENT_DECLINED`는 `FAILED`를 커밋한 **뒤에** 던진다. 상태를 바꾸는 트랜잭션 안에서 예외를 던지면 `FAILED`까지 롤백된다.
- 승인됐는데 주문이 이미 `FAILED`라 확정이 롤백됐을 때의 응답은 미정이다. (Q24)

**다시 보내면** (제안): PG를 다시 부르지 않는다. 같은 `paymentKey`면 지금 상태를 답한다. `CONFIRMED`는 200, `APPROVING`과 `UNKNOWN`은 202, `FAILED`는 409 `PAYMENT_NOT_PAYABLE`이다.

## 예치금 결제: `POST /payments/orders/{orderId}/deposit`

충전해 둔 캐시와 포인트로 주문 전액을 낸다. PG를 거치지 않아 응답을 받으면 끝난다.

규칙: [예치금으로 회차 결제](spec.md#4-예치금으로-회차-결제)

**경로 변수:** `orderId`(UUID)

**요청 본문**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `pointAmount` | 정수 | 필수 | 사용할 포인트. 0 이상. 쓰지 않으면 0을 보낸다 |

캐시로 낼 금액은 보내지 않는다. 서버가 결제 금액에서 `pointAmount`를 빼서 정한다.

```json
{ "pointAmount": 300 }
```

**성공 응답:** 200. 본문은 [결제 응답](#결제-응답)이다. `method`는 `DEPOSIT`, `status`는 `CONFIRMED`, `pgOrderId`는 `null`이다. 남은 잔액은 [잔액 조회](#잔액-조회-get-mewallet)로 본다.

**오류 응답**

| 상태 | `code` | 언제 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `pointAmount`가 없거나 음수다 |
| 404 | `PAYMENT_NOT_FOUND` | 그 주문의 결제가 없거나 내 것이 아니다 |
| 409 | `PAYMENT_NOT_PAYABLE` | 결제가 `READY`가 아니다. 이미 끝났거나 카드 승인을 확인하는 중이다 |
| 409 | `POINT_LIMIT_EXCEEDED` | `pointAmount`가 가진 포인트나 결제 금액보다 많다 |
| 409 | `CASH_NOT_ENOUGH` | 캐시가 모자란다. 화면은 충전을 안내한다 |

- 오류가 나면 잔액과 결제가 바뀌지 않는다. `CASH_NOT_ENOUGH`를 받아도 결제는 `READY`라서, 만료되기 전에 충전하고 다시 부를 수 있다.

**다시 보내면:** 409 `PAYMENT_NOT_PAYABLE`이고 돈은 한 번만 빠진다. 앞 요청의 응답을 받지 못했다면 [주문의 결제 조회](#주문의-결제-조회-get-paymentsordersorderid)로 확인한다.

## 캐시 충전 요청: `POST /payments/charges`

충전할 결제를 만든다. 돈은 아직 나가지 않는다. 이어서 PG 결제창에서 인증하고 [카드 결제 승인](#카드-결제-승인-post-paymentsconfirm)을 부른다.

규칙: [캐시 충전](spec.md#5-캐시-충전)

**요청 헤더**

| 이름 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `Idempotency-Key` | UUID | 필수 | 화면이 충전 한 번마다 새로 만드는 값. 같은 충전을 다시 보낼 때는 같은 값을 쓴다 |

**요청 본문**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `amount` | 숫자 | 필수 | 충전할 금액. 1,000원 이상 1,000,000원 이하, 1,000원 단위 (제안) |

금액을 1,000원 단위로 받으면 5% 보너스가 늘 정수(1,000원에 50포인트)라서 충전 쪽의 원 미만 처리(Q7)가 필요 없다. 상한은 임의 값이다.

```json
{ "amount": 10000 }
```

**성공 응답**

| 상태 | 언제 |
|---|---|
| 201 | 새 결제를 만들었다. `Location` 헤더에 `/payments/{paymentId}`를 넣는다 |
| 200 | 같은 키로 만든 결제가 이미 있어 그 결제를 돌려준다. `status`는 `READY`가 아닐 수 있다 |

본문은 [결제 응답](#결제-응답)이다. `purpose`는 `CHARGE`, `orderId`는 `null`이다.

**오류 응답**

| 상태 | `code` | 언제 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `amount`가 없거나 규칙에 맞지 않는다 |
| 400 | `BAD_REQUEST` | `Idempotency-Key` 헤더가 없거나 UUID 형식이 아니다 |
| 409 | `IDEMPOTENCY_KEY_REUSED` | 같은 키로 다른 금액을 보냈다 |

- 보너스 포인트는 승인될 때 함께 쌓인다. 비율 5%는 임의 값이다. (Q19)
- 충전은 매출이 아니라서 정산에 알리지 않는다.

**다시 보내면:** 200으로 같은 결제를 받는다. 그 결제가 `FAILED`면 새 키로 다시 요청한다.

## 잔액 조회: `GET /me/wallet`

내 캐시와 포인트 잔액을 돌려준다.

규칙: [잔액과 이용 내역 조회](spec.md#8-잔액과-이용-내역-조회)

**성공 응답:** 200. 충전한 적이 없어 지갑이 없으면 둘 다 0이다. (제안)

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `cashBalance` | 숫자 | 불가 | 캐시 잔액 |
| `pointBalance` | 정수 | 불가 | 포인트 잔액 |

```json
{ "cashBalance": 9600.00, "pointBalance": 200 }
```

**오류 응답:** 공통 오류 말고는 없다.

`/me/wallet/**`은 게이트웨이에 아직 없다. `gateway-server.yml`의 `payment-route`에 더해야 밖에서 부를 수 있다. 장바구니와 주문 내역(`/me/cart`, `/me/orders`)에 맞춰 정한 경로다.

## 이용 내역 조회: `GET /me/wallet/histories`

캐시나 포인트가 바뀐 내역을 최신순으로 돌려준다.

규칙: [잔액과 이용 내역 조회](spec.md#8-잔액과-이용-내역-조회)

**쿼리 파라미터**

| 이름 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `kind` | 문자열 | 선택 | `CASH`나 `POINT`. 없으면 모두 |
| `page` | 정수 | 선택 | 쪽 번호. 0부터 센다. 기본 0, 최대 1,000,000 |
| `size` | 정수 | 선택 | 한 쪽의 개수. 1~100, 기본 20 |

**성공 응답:** 200. 감싸는 모양은 [주문 내역 조회](../order/api.md#주문-내역-조회-get-meorders)와 같은 초안이다. (Q12)

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `items[].historyId` | UUID | 불가 | 이력 식별자 |
| `items[].kind` | 문자열 | 불가 | `CASH`, `POINT` |
| `items[].type` | 문자열 | 불가 | `CHARGE` 충전, `REWARD` 보너스, `USE` 사용, `REFUND` 환불 |
| `items[].amount` | 숫자 | 불가 | 바뀐 양. 늘면 양수, 줄면(`USE`) 음수 (제안) |
| `items[].paymentId` | UUID | 가능 | 결제. 환불 이력이면 `null` |
| `items[].refundId` | UUID | 가능 | 환불. 환불 이력에만 있다 |
| `items[].createdAt` | 문자열 | 불가 | 바뀐 시각 |
| `page`, `size`, `totalElements`, `totalPages` | 숫자 | 불가 | 쪽 정보 |

```json
{
  "items": [
    {
      "historyId": "0193f2c4-5d6e-7f80-91a2-b3c4d5e6f708",
      "kind": "CASH",
      "type": "USE",
      "amount": -400.00,
      "paymentId": "0193f2c4-1a2b-7c3d-8e4f-5a6b7c8d9e0f",
      "refundId": null,
      "createdAt": "2026-12-28T08:00:00Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

**오류 응답**

| 상태 | `code` | 언제 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `page`나 `size`가 범위를 벗어났다 |

## 환불 응답

환불 요청과 환불 조회가 함께 쓴다. 회차마다 하나다.

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `refundId` | UUID | 불가 | 환불 식별자. 정산도 이 값으로 같은 환불인지 가린다 |
| `orderItemId` | UUID | 불가 | 환불하는 주문 항목 |
| `amount` | 숫자 | 불가 | 환불 금액. 항목 `price` 전액이다 |
| `status` | 문자열 | 불가 | 환불 상태. 아래 표 |

| `status` | 뜻 | 화면이 할 일 |
|---|---|---|
| `REQUESTED` | 열람 정지나 PG 취소를 기다리는 중 | 처리 중으로 보여 주고 나중에 다시 조회한다 |
| `UNKNOWN` | PG가 답하지 않아 결과를 확인하는 중 | 위와 같다 |
| `COMPLETED` | 낸 곳으로 돌려줬다 | 완료를 보여 준다 |
| `FAILED` | 이미 읽었거나 PG가 거절했다 | 환불하지 못했다고 보여 준다 |

`FAILED`의 이유는 지금 구분할 수 없다. `refund` 테이블과 `RefundResult`에 이유가 없기 때문이다. 독자에게는 "이미 읽어서 환불할 수 없다"를 알려 주는 편이 나으므로, 둘에 이유(`ALREADY_READ`, `PG_REJECTED`)를 더하고 응답에 `failureReason`을 넣을 것을 권한다.

## 회차 환불 요청: `POST /orders/{orderId}/refunds`

읽지 않은 회차를 환불해 달라고 요청한다. 한 번에 여러 회차를 담을 수 있다. (Q40) 요청은 주문이 받아 확인하고, 회차마다 `PaymentFacade.requestRefund`를 한 번씩 부른다.

규칙: [회차 환불](spec.md#7-회차-환불), [주문과 결제의 계약](../order/spec.md#7-결제-패키지와의-계약)

**경로 변수:** `orderId`(UUID)

**요청 본문**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `orderItemIds` | UUID 배열 | 필수 | 환불할 주문 항목. 1개 이상 50개 이하, 중복 불가 |

금액은 받지 않는다. 회차 단위로 전액만 환불한다. 정산도 회차 하나의 배분을 통째로 무효로 바꾸므로 일부 금액만 환불할 수 없다.

```json
{
  "orderItemIds": [
    "0193f2b1-1a2c-7d4e-9f50-6b7c8d9e0f1a",
    "0193f2b1-1a2d-7e5f-a061-7c8d9e0f1a2b"
  ]
}
```

**일부만 환불할 수 있을 때** (Q41의 제안)

1. **주문이 미리 확인할 수 있는 조건:** 본인 항목, `PAID`, 결제 후 72시간 이내. 하나라도 걸리면 전체를 거절하고 환불을 시작하지 않는다.
2. **시작한 뒤에야 아는 결과:** 이미 읽음, PG 거절. 회차마다 결과를 따로 담는다. 앞 회차의 돈을 이미 돌려줬을 수 있어 전체를 되돌릴 수 없다.

**성공 응답:** 200. 요청을 처리했다는 뜻이고 모든 회차가 환불됐다는 뜻이 아니다. 회차마다 `status`를 봐야 한다. 한 회차만 요청했는데 이미 읽었어도 200에 `FAILED`다.

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `refunds` | 배열 | 불가 | 요청한 순서대로 회차마다 하나. 모양은 [환불 응답](#환불-응답)이다 |

```json
{
  "refunds": [
    {
      "refundId": "0193f3a0-1b2c-7d3e-8f40-5a6b7c8d9e01",
      "orderItemId": "0193f2b1-1a2c-7d4e-9f50-6b7c8d9e0f1a",
      "amount": 700.00,
      "status": "COMPLETED"
    },
    {
      "refundId": "0193f3a0-2c3d-7e4f-9051-6b7c8d9e0f12",
      "orderItemId": "0193f2b1-1a2d-7e5f-a061-7c8d9e0f1a2b",
      "amount": 700.00,
      "status": "FAILED"
    }
  ]
}
```

**오류 응답:** 아래 오류가 나면 어떤 회차도 환불을 시작하지 않는다.

| 상태 | `code` | 언제 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `orderItemIds`가 없거나 비었거나, 중복이 있거나, 50개를 넘는다 |
| 404 | `ORDER_NOT_FOUND` | 주문이 없거나 내 주문이 아니다 |
| 404 | `ORDER_ITEM_NOT_FOUND` | 그 주문에 없는 항목이 있다 |
| 409 | `ORDER_ITEM_NOT_REFUNDABLE` | `PAID`가 아닌 항목이 있다. 결제되지 않았거나 이미 환불됐다 |
| 409 | `REFUND_PERIOD_EXPIRED` | 결제 후 72시간이 지났다 |

아직 정하지 못한 경우:

- `content-service`에 열람 자격이 생기기 전의 환불 (Q34), 대여 기간이 끝난 미열람 회차 (Q9)

**다시 보내면** (제안): 환불을 처리하는 중인 회차는 새로 시작하지 않고 지금 상태를 돌려준다. 이미 환불이 끝난 회차가 섞여 있으면 409 `ORDER_ITEM_NOT_REFUNDABLE`이고, 72시간이 지났으면 409 `REFUND_PERIOD_EXPIRED`다. 그래서 결과를 확인할 때는 다시 요청하지 말고 [환불 조회](#환불-조회-get-ordersorderidrefunds)를 쓴다. `requestRefund`가 기존 환불을 돌려주도록 주문과 결제가 함께 정해야 한다. `FAILED`인 회차를 다시 시작할지는 미정이라(Q4) 정해질 때까지 `FAILED`를 그대로 돌려준다.

## 환불 조회: `GET /orders/{orderId}/refunds`

주문의 환불을 모두 돌려준다. 환불 요청에서 `REQUESTED`나 `UNKNOWN`을 받았을 때 결과를 확인하는 데 쓴다. 주문은 환불 처리 중인지 알지 못하므로 결제 패키지가 답한다.

**경로 변수:** `orderId`(UUID)

**성공 응답:** 200. 모양은 [환불 요청](#회차-환불-요청-post-ordersorderidrefunds)의 성공 응답과 같다. 요청한 시각 순으로 준다. (제안) 환불이 없으면 `refunds`가 빈 배열이다.

**오류 응답**

| 상태 | `code` | 언제 |
|---|---|---|
| 404 | `PAYMENT_NOT_FOUND` | 그 주문의 결제가 없거나 내 것이 아니다 |

## 정산과의 연결

이 문서의 API는 `settlement-service`를 직접 부르지 않는다. 결제가 내부 이벤트로 주문에 알리고, 주문이 `outbox_event`에 기록해 Kafka로 보낸다. Kafka가 들어오기 전에 정산의 API를 따로 부르지 않는다. (Q27) 정산이 실패해도 독자의 결제와 환불 응답은 달라지지 않는다.

이벤트에 담는 값의 기준은 [spec.md의 9장](spec.md#9-다른-서비스에-보내는-이벤트)이다. 여기에는 2026-12-30에 `settlement-service`의 코드와 맞춰 본 결과만 적는다.

### 지금 있는 것과 없는 것

| | 상태 |
|---|---|
| 정산의 내부 API: 배분 생성, 환불 보류, 환불 결과 반영 | 있다 |
| `order-service`에서 정산으로 보내는 코드, Kafka | 없다. 결제가 확정되면 `outbox_event`에 저장하는 것까지만 있다. 지금은 확정된 매출이 정산에 가지 않는다 |
| 정산의 이벤트 수신 | 없다 |
| 예치금 환불을 `RefundCompleted`만으로 처리 (Q5) | 정산이 하기로 했지만 아직 없다. 보류 없이 결과만 보내면 404 `REFUND_HOLD_NOT_FOUND`다 |

### API마다 정산에 일어나는 일

"정산이 할 일"은 이벤트가 연결된 뒤의 모습이다. 대응하는 정산 API로 지금 확인할 수 있는 동작을 기준으로 적었다.

| 이 문서의 API와 결과 | 외부 이벤트 | 정산이 할 일 | 대응하는 정산 API |
|---|---|---|---|
| 카드 승인 `CONFIRMED` (회차), 예치금 결제 | `PaymentConfirmed` | 항목마다 배분을 만든다 (`CALCULATED`) | `POST /internal/settlements/allocations` |
| 결제 `FAILED`·`UNKNOWN`, 충전 전부 | 없음 | 없음 | |
| 카드 환불, 열람을 멈춘 뒤 | `RefundRequested` | 배분을 지급에서 멈춘다 (`HELD`) | `POST /internal/settlements/refund-holds` |
| 카드 환불 `COMPLETED` | `RefundCompleted` | 배분을 무효로 바꾼다 (`VOID`) | `POST /internal/settlements/refund-holds/release` (`SUCCEEDED`) |
| 카드 환불 `FAILED` (PG 거절) | `RefundRejected` | 보류를 풀고 되돌린다 | 위와 같음 (`FAILED`) |
| 예치금 환불 `COMPLETED` | `RefundCompleted`만 | 보류와 무효를 한 번에 한다 (Q5, 미구현) | 아직 없음 |
| 환불 `FAILED` (이미 읽음) | 없음 | 없음. 매출이 그대로 남는다 | |
| 환불 `REQUESTED` (열람 정지 전) | 없음 | 없음. 이때는 지급이 멈추지 않는다 | |
| 환불 `UNKNOWN` | 없음 | `HELD`를 유지한다 | |

### 정산이 받는 값과 맞춰 보기

| 정산의 필드 | 우리 쪽 값 | 확인한 내용 |
|---|---|---|
| `orderItemId`, `creatorId` | 주문 항목 | 정산은 이 조합마다 배분을 하나만 만든다 |
| `basisAmount` | 항목의 `price` | 0보다 크고 소수 둘째 자리까지여야 한다. 포인트로 낸 금액도 포함한 전액이다 (Q27) |
| `approvedAt` | 결제의 `approvedAt` | 정산이 한국 시각으로 어느 달 매출인지 정한다. 이미 만든 배분과 값이 다르면 409 `ALLOCATION_CONFLICT`다 |
| `revenueSourceType` | **이벤트에 없다** | 필수 값이고 지금은 `RENTAL_SALE` 하나다. `PaymentConfirmed`에 더할 것을 권한다 (Q21) |
| `paymentId`, `refundId` | 내부 이벤트 | 같은 `refundId`로 온 요청은 같은 환불로 본다 |
| `occurredAt` | 환불 내부 이벤트의 `occurredAt` | 아래 규칙을 지켜야 한다 |

### 결제가 지켜야 하는 것 (제안)

1. **`approvedAt`은 PG가 승인한 시각을 쓴다.** `UNKNOWN`을 나중에 조회해 확정할 때도 조회한 시각이 아니라 PG의 승인 시각이다. 월말에 조회가 다음 달로 넘어가면 매출의 달이 바뀐다. 예치금 결제는 서버가 차감한 시각이다.
2. **환불의 `occurredAt`은 우리 서버의 시계로 채우고, 같은 환불에서 항상 뒤의 이벤트가 더 늦어야 한다.** 정산은 앞서 반영한 시각보다 늦지 않은 결과를 오류 없이 무시한다. PG가 준 취소 시각을 쓰면 시계가 다르거나 초 단위까지만 있어 `RefundRequested`보다 이를 수 있고, 그러면 환불이 끝났는데 배분이 `HELD`에 남는다.
3. **같은 주문 항목의 이벤트는 순서대로 전달한다.** 배분보다 환불 요청이 먼저 오면 404 `ALLOCATION_NOT_FOUND`, 보류보다 결과가 먼저 오면 404 `REFUND_HOLD_NOT_FOUND`다. 받는 쪽은 이 404를 버리지 말고 다시 시도해야 한다. 토픽과 키는 [이슈 118](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/118)에서 정한다.
4. **끝나지 않은 환불을 지급일 전에 확정한다.** 지급은 매출이 난 달의 다음 달 15일이다. 월말 결제라도 72시간 규칙이면 여유가 있지만, 끝나지 않은 채 지급일을 넘기면 아래처럼 처리할 방법이 없다. 재시도 한도(Q31)와 조회 주기(Q18)를 정할 때 이 날짜를 넘지 않게 한다.

| 지급일을 넘긴 환불 | 정산의 응답 |
|---|---|
| 열람 정지 전(`REQUESTED`)이라 보류가 없었고, 배분이 이미 지급됨 | 보류 요청이 409 `REFUND_HOLD_NOT_ALLOWED` |
| 보류한 채 나머지가 지급된 뒤 PG가 거절함 | 결과 반영이 409 `REFUND_FAILED_AFTER_PAYOUT`. 창작자에게 다시 지급하는 기능이 아직 없다 |

정산 쪽 규칙: [정산 설계 계획](../../../settlement-service/docs/settlement-plan.md)

## 오류 코드 모음

결제가 새로 만드는 코드는 `com.subart.payment.domain`의 `PaymentErrorCode`에 둔다. 한 번 내보낸 이름은 바꿀 수 없으므로(팀) 구현하기 전에 이름을 확정한다.

| 코드 | 상태 | 두는 곳 | 내는 API |
|---|---|---|---|
| `BAD_REQUEST` | 400 | `common`이 자동으로 붙인다 | 모두 |
| `VALIDATION_FAILED` | 400 | `common` | 카드 승인, 예치금 결제, 충전 요청, 이용 내역, 환불 요청 |
| `LOGIN_REQUIRED` | 401 | `common` | 모두 |
| `PAYMENT_AMOUNT_MISMATCH` | 400 | `PaymentErrorCode` (새로 만듦) | 카드 승인 |
| `PAYMENT_NOT_FOUND` | 404 | `PaymentErrorCode` (새로 만듦) | 결제 조회 둘, 카드 승인, 예치금 결제, 환불 조회 |
| `PAYMENT_NOT_PAYABLE` | 409 | `PaymentErrorCode` (새로 만듦) | 카드 승인, 예치금 결제 |
| `PAYMENT_DECLINED` | 409 | `PaymentErrorCode` (새로 만듦) | 카드 승인 |
| `POINT_LIMIT_EXCEEDED` | 409 | `PaymentErrorCode` (새로 만듦) | 예치금 결제 |
| `CASH_NOT_ENOUGH` | 409 | `PaymentErrorCode` (새로 만듦) | 예치금 결제 |
| `IDEMPOTENCY_KEY_REUSED` | 409 | `PaymentErrorCode` (새로 만듦) | 충전 요청 |
| `ORDER_NOT_FOUND` | 404 | `OrderErrorCode` (이미 있음) | 환불 요청 |
| `ORDER_ITEM_NOT_FOUND` | 404 | `OrderErrorCode` (새로 만듦) | 환불 요청 |
| `ORDER_ITEM_NOT_REFUNDABLE` | 409 | `OrderErrorCode` (새로 만듦) | 환불 요청 |
| `REFUND_PERIOD_EXPIRED` | 409 | `OrderErrorCode` (새로 만듦) | 환불 요청 |

정산의 오류 코드는 서비스 사이에서만 쓰고 독자에게 내보내지 않는다.

## 확인이 필요한 것

이 문서는 아래의 권하는 쪽으로 썼다. 다르게 정하면 해당 절을 고친다.

| 정할 것 | 권하는 쪽 | 누구와 |
|---|---|---|
| 여러 회차 가운데 일부만 환불할 수 있을 때 (Q41) | 미리 확인할 수 있는 조건은 전체 거절, 그 뒤의 결과는 회차마다 따로 | 결제 |
| 충전 금액의 단위와 한도 (Q7) | 1,000원 단위, 1,000원~1,000,000원 | 결제 |
| 환불 실패 이유를 알려 줄지 | `refund`와 `RefundResult`에 이유를 더하고 응답에 넣는다 | 결제 |
| `PaymentConfirmed`에 `revenueSourceType`을 담을지 (Q21) | 담는다 | 정산 |
| 예치금 환불을 `RefundCompleted`만으로 처리하는 기능의 시점 (Q5) | 이벤트를 연결하기 전 | 정산 |
| PG 확정 | 토스페이먼츠. 쓸 예정이지만 아직 확정은 아니다 | 결제 |
