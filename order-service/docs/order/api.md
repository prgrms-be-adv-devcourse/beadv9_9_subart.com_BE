# 주문 API

기준일 2026-12-31. 규칙은 [spec.md](spec.md)에, 미정(Q번호)은 [open-questions.md](../open-questions.md)에 있다.

## 구현 상태

| API | 하는 일 | 성공 | 구현 상태 | PR |
|---|---|---|---|---|
| [`GET /orders/cart`](#장바구니-조회-get-orderscart) | 장바구니 조회 | 200 | ✅ 완료 | [102](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/102) |
| [`POST /orders/cart/items`](#장바구니-담기-post-orderscartitems) | 장바구니 담기 | 201 | ✅ 완료 | [102](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/102) |
| [`DELETE /orders/cart/items/{unitId}`](#장바구니-빼기-delete-orderscartitemsunitid) | 장바구니 빼기 | 204 | ✅ 완료 | [102](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/102) |
| [`POST /orders`](#주문-생성-post-orders) | 주문 생성 | 201, 200 | 🟡 일부 임시 (결제) | [106](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/106) |
| [`GET /orders/{orderId}`](#주문-조회-get-ordersorderid) | 주문 한 건 조회 | 200 | ✅ 완료 | [108](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/108) |
| [`GET /orders`](#주문-내역-조회-get-orders) | 주문 내역 조회 | 200 | ✅ 완료. 목록을 감싸는 모양은 초안이다 (Q12) | [108](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/108) |
| [`POST /orders/{orderId}/refunds`](#회차-환불-요청-post-ordersorderidrefunds) | 회차 환불 요청 | 200 | 🟡 일부 임시 (결제). 지금은 확인을 통과하면 500이다 | |
| 경로 미정 | 내 대여 조회 | | ❔ 미정 (Q17) | |
| `GET /internal/orders/rentals` (소설 쪽 초안) | 대여 확인. 서비스 사이의 호출 | | ❔ 미정. [이슈 91](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/91)에서 만든다 | |

- ✅ **완료:** 이 문서대로 동작하고 테스트가 있다.
- 🟡 **일부 임시:** 부를 수 있지만 다른 서비스나 패키지가 없어 일부를 임시 구현으로 채웠다. 괄호 안이 임시인 부분이다. 지금 주문 생성의 결제는 저장하지 않고, 환불은 결제에 구현이 없어 500 `INTERNAL_ERROR`로 끝난다.
- ⬜ **미구현:** 요청과 응답을 정했고 코드가 없다. 지금은 해당하는 API가 없다.
- ❔ **미정:** 경로나 요청, 응답을 아직 정하지 않았다.

API를 추가하거나 바꾸는 PR에서 이 표도 함께 고친다. 회원을 `memberId` 헤더로 받는 것은 모든 API에 해당하는 임시 방식이라 표에 따로 적지 않는다. (Q14)

아직 정하지 않은 API:

- 내 대여 조회. 대여 이용권의 원본을 `order-service`가 가지므로 주문의 API로 두는 것을 제안한다 (Q17)
- 대여 확인. 이벤트가 늦을 때 `content-service`가 회원과 회차로 대여를 묻는다. 경로와 응답은 소설 담당과 맞춘 뒤 적는다
- 결제, 충전, 지갑 (Q6). 정해지면 `docs/payment/api.md`를 만든다.

회차 본문과 첫 열람 기록은 `content-service`가 맡으므로 이 문서에 적지 않는다.

## 공통

- 경로는 모두 `/orders`로 시작하고, 게이트웨이의 `/orders/**` 라우트로 들어온다.
- 회원은 임시로 `memberId` 헤더(정수)로 받는다. 없으면 401 `LOGIN_REQUIRED`다. (Q14)
- 성공 응답은 감싸지 않고 그대로 돌려준다. (팀)
- 오류는 `common`의 Problem Details이고 `Content-Type`은 `application/problem+json`이다. 분기는 `code`로 한다. `detail`의 문구는 바뀔 수 있고, 이 문서의 `detail` 예시는 제안이다. (팀)
- `VALIDATION_FAILED`일 때만 `errors`에 틀린 필드와 이유가 붙는다. (팀)
- 식별자는 숫자(Long)다. 문자열로 감싸지 않는다. (팀)
- 시각은 UTC의 ISO 8601 문자열, 금액은 원 단위 숫자다.
- 예상하지 못한 오류는 500 `INTERNAL_ERROR`다. API마다 따로 적지 않는다. (팀)

입력값 오류의 예시:

```json
{
  "detail": "요청 값이 올바르지 않습니다.",
  "instance": "/orders",
  "status": 400,
  "title": "Bad Request",
  "code": "VALIDATION_FAILED",
  "errors": [
    { "field": "unitIds", "message": "비어 있을 수 없습니다" }
  ]
}
```

## 주문 응답

주문 생성과 주문 조회가 함께 쓴다.

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `orderId` | 정수 | 불가 | 주문 식별자 |
| `orderNo` | 문자열 | 불가 | 고객에게 보이는 주문번호. 한국 날짜와 무작위 8자리 (Q11) |
| `status` | 문자열 | 불가 | 주문 상태. 아래 표 |
| `totalAmount` | 숫자 | 불가 | 항목 `price`의 합. 환불해도 바뀌지 않는다 |
| `createdAt` | 문자열 | 불가 | 주문 시각 |
| `items` | 배열 | 불가 | 주문 항목. 하나 이상 |
| `items[].orderItemId` | 정수 | 불가 | 주문 항목 식별자. 환불 단위 |
| `items[].unitId` | 정수 | 불가 | 회차 |
| `items[].price` | 숫자 | 불가 | 주문 시점의 가격 |
| `items[].status` | 문자열 | 불가 | 항목 상태. 아래 표 |
| `items[].rentalEndsAt` | 문자열 | 가능 | 대여가 끝나는 시각. `PENDING`과 `CANCELED`에서는 `null`이고, 환불해도 값이 남는다 |

| 상태값 | 주문 | 항목 |
|---|---|---|
| `PENDING` | 결제 대기. 결제 결과를 확인하는 중일 때도 이 값이다 | 결제 대기 |
| `PAID` | 결제 확정. 항목을 환불해도 이 값이다 | 결제 확정 |
| `FAILED` | 결제 거절, 만료, 새 주문으로 교체 | 쓰지 않는다 |
| `CANCELED` | 쓰지 않는다 | 결제되지 않고 끝남 |
| `REFUNDED` | 쓰지 않는다 | 환불 완료 |

`rentalEndsAt`이 남았어도 환불 중이거나 환불한 회차는 읽을 수 없다. 읽을 수 있는지는 본문을 주는 `content-service`가 판단한다.

상태가 바뀌는 조건: [상태 전이](spec.md#3-상태-전이)

## 장바구니 조회: `GET /orders/cart`

내가 담아 둔 회차를 돌려준다. 로그인한 회원이 부른다.

규칙: [장바구니](spec.md#6-장바구니와-조회-규칙)

**요청 헤더**

| 이름 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `memberId` | 정수 | 필수 | 요청한 회원. 임시 헤더 (Q14) |

**성공 응답:** 200. 항목 배열이고, 담은 것이 없으면 빈 배열이다. 쪽을 나누지 않는 목록이라 감싸지 않는다. (Q12)

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `[].unitId` | 정수 | 불가 | 회차. 뺄 때도 이 값을 쓴다 |
| `[].createdAt` | 문자열 | 불가 | 담은 시각 |

```json
[
  {
    "unitId": 101,
    "createdAt": "2026-12-28T06:50:00Z"
  }
]
```

- 최근에 담은 순으로 준다. (제안)
- 회차 제목과 현재 가격은 넣지 않는다. (Q36)

**오류 응답**

| 상태 | `code` | 언제 |
|---|---|---|
| 400 | `BAD_REQUEST` | `memberId`가 숫자가 아니다 |
| 401 | `LOGIN_REQUIRED` | `memberId` 헤더가 없다 |

## 장바구니 담기: `POST /orders/cart/items`

회차 하나를 장바구니에 담는다. 로그인한 회원이 부른다. 담아 두어도 가격은 고정되지 않는다.

규칙: [장바구니](spec.md#6-장바구니와-조회-규칙)

**요청 헤더**

| 이름 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `memberId` | 정수 | 필수 | 요청한 회원. 임시 헤더 (Q14) |

**요청 본문**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `unitId` | 정수 | 필수 | 담을 회차 |

```json
{ "unitId": 101 }
```

**성공 응답:** 201. 담은 항목이며 필드는 [장바구니 조회](#장바구니-조회-get-orderscart)의 항목 하나와 같다.

```json
{
  "unitId": 101,
  "createdAt": "2026-12-28T06:50:00Z"
}
```

**오류 응답**

| 상태 | `code` | 언제 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `unitId`가 없다 |
| 400 | `BAD_REQUEST` | 본문이 JSON이 아니거나 식별자가 숫자가 아니다 |
| 401 | `LOGIN_REQUIRED` | `memberId` 헤더가 없다 |
| 409 | `CART_ITEM_DUPLICATED` | 이미 담은 회차다 |

```json
{
  "detail": "이미 장바구니에 담은 회차입니다.",
  "instance": "/orders/cart/items",
  "status": 409,
  "title": "Conflict",
  "code": "CART_ITEM_DUPLICATED"
}
```

- 대여 중이거나 무료인 회차도 담긴다. 주문할 때 거절된다. (Q16)
- 없는 회차인지 확인하지 않고 담는다. 주문할 때 `UNIT_NOT_FOR_SALE`로 거절된다. (Q37)

**다시 보내면:** 409 `CART_ITEM_DUPLICATED`이고 항목은 하나로 유지된다.

## 장바구니 빼기: `DELETE /orders/cart/items/{unitId}`

장바구니에서 회차 하나를 뺀다. 로그인한 회원이 부른다.

규칙: [장바구니](spec.md#6-장바구니와-조회-규칙)

**요청 헤더**

| 이름 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `memberId` | 정수 | 필수 | 요청한 회원. 임시 헤더 (Q14) |

**경로 변수**

| 이름 | 자료형 | 설명 |
|---|---|---|
| `unitId` | 정수 | 뺄 회차. 장바구니 항목의 식별자가 아니다 |

**성공 응답:** 204. 본문이 없다. 담겨 있지 않은 회차여도 204다.

**오류 응답**

| 상태 | `code` | 언제 |
|---|---|---|
| 400 | `BAD_REQUEST` | `unitId`나 `memberId`가 숫자가 아니다 |
| 401 | `LOGIN_REQUIRED` | `memberId` 헤더가 없다 |

**다시 보내면:** 똑같이 204다.

## 주문 생성: `POST /orders`

회차 하나 이상을 묶어 결제 대기 주문을 만든다. 돈은 아직 나가지 않는다. 로그인한 회원이 부른다.

규칙: [주문 생성 절차](spec.md#5-주문-생성-절차), [불변 조건](spec.md#4-불변-조건)

**요청 헤더**

| 이름 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `memberId` | 정수 | 필수 | 주문하는 회원. 로그인 헤더가 정해질 때까지 쓰는 임시 헤더 (Q14) |

**요청 본문**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `unitIds` | 정수 배열 | 필수 | 주문할 회차. 1개 이상, 중복 불가. 최대 50개 (Q13) |

금액은 보내지 않는다. 서버가 주문 시점의 가격을 읽는다.

```json
{
  "unitIds": [
    101,
    102
  ]
}
```

**성공 응답**

| 상태 | 언제 |
|---|---|
| 201 | 새 주문을 만들었다. `Location` 헤더에 `/orders/{orderId}`를 넣는다 (제안, 음악 API와 같은 방식) |
| 200 | 회차 구성과 가격이 같은 결제 대기 주문이 이미 있어 그 주문을 돌려준다 |

본문은 두 경우 모두 [주문 응답](#주문-응답)이다. 주문과 항목의 `status`는 `PENDING`이고 `rentalEndsAt`은 `null`이다.

```json
{
  "orderId": 5001,
  "orderNo": "20261228-7K3M9QXT",
  "status": "PENDING",
  "totalAmount": 1400.00,
  "createdAt": "2026-12-28T07:00:00Z",
  "items": [
    {
      "orderItemId": 9001,
      "unitId": 101,
      "price": 700.00,
      "status": "PENDING",
      "rentalEndsAt": null
    },
    {
      "orderItemId": 9002,
      "unitId": 102,
      "price": 700.00,
      "status": "PENDING",
      "rentalEndsAt": null
    }
  ]
}
```

**오류 응답**

회차가 하나라도 걸리면 전체를 거절하고 새 주문을 만들지 않는다.

| 상태 | `code` | 언제 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `unitIds`가 없거나 비었거나, 중복이 있거나, 상한을 넘는다 |
| 400 | `BAD_REQUEST` | 본문이 JSON이 아니거나 식별자가 숫자가 아니다 |
| 401 | `LOGIN_REQUIRED` | `memberId` 헤더가 없다 |
| 409 | `UNIT_NOT_FOR_SALE` | 없거나 팔지 않는 회차가 있다. 무료 회차도 여기에 든다 |
| 409 | `UNIT_ALREADY_RENTED` | 대여 중이거나 환불 처리 중인 회차가 있다 |
| 409 | `ORDER_PAYMENT_IN_PROGRESS` | 회차가 겹치는 다른 주문의 결제를 확인하는 중이다. 같은 회차의 주문이 동시에 겹쳤을 때도 나온다. 이때 같은 요청을 다시 보내면 먼저 만들어진 주문을 받는다 |
| 503 | `UNIT_LOOKUP_FAILED` | `content-service`가 제한 시간 안에 답하지 않거나, 오류를 내거나, 약속과 다른 값을 답했다 (Q39) |

```json
{
  "detail": "이미 대여 중인 회차가 있습니다.",
  "instance": "/orders",
  "status": 409,
  "title": "Conflict",
  "code": "UNIT_ALREADY_RENTED"
}
```

- 어느 회차 때문에 거절됐는지는 알려 주지 않는다. (Q38)
- `UNIT_LOOKUP_FAILED`는 회차가 아니라 조회의 문제다. 화면은 회차를 빼지 않고 잠시 뒤 다시 시도하도록 안내한다. (Q39)

**다시 보내면**

- 결제 대기 중에 같은 요청을 다시 보내면 주문이 늘지 않고 200으로 같은 주문을 받는다. 그사이 회차 가격이 바뀌었다면 아래와 같이 처리한다.
- 회차가 일부만 겹치거나 가격이 바뀐 요청을 보내면, 기존 주문의 결제가 시작되지 않았을 때(`READY`) 기존 주문은 `FAILED`가 되고 새 주문을 201로 받는다. 화면이 들고 있던 이전 `orderId`로는 결제할 수 없다.

## 주문 조회: `GET /orders/{orderId}`

내 주문 한 건과 항목을 돌려준다. 로그인한 회원이 부른다.

규칙: [불변 조건 I8](spec.md#4-불변-조건), [상태 전이](spec.md#3-상태-전이)

**요청 헤더**

| 이름 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `memberId` | 정수 | 필수 | 요청한 회원. 임시 헤더 (Q14) |

**경로 변수**

| 이름 | 자료형 | 설명 |
|---|---|---|
| `orderId` | 정수 | 주문 식별자. 주문번호(`orderNo`)가 아니다 |

**성공 응답:** 200. 본문은 [주문 응답](#주문-응답)이다. 실패하거나 환불한 항목도 상태와 함께 보인다. 아래는 결제가 확정된 주문이며, 대여 시간은 72시간이다(Q10).

```json
{
  "orderId": 5001,
  "orderNo": "20261228-7K3M9QXT",
  "status": "PAID",
  "totalAmount": 1400.00,
  "createdAt": "2026-12-28T07:00:00Z",
  "items": [
    {
      "orderItemId": 9001,
      "unitId": 101,
      "price": 700.00,
      "status": "PAID",
      "rentalEndsAt": "2026-12-31T07:05:00Z"
    },
    {
      "orderItemId": 9002,
      "unitId": 102,
      "price": 700.00,
      "status": "PAID",
      "rentalEndsAt": "2026-12-31T07:05:00Z"
    }
  ]
}
```

**오류 응답**

| 상태 | `code` | 언제 |
|---|---|---|
| 400 | `BAD_REQUEST` | `orderId`나 `memberId`가 숫자가 아니다 |
| 401 | `LOGIN_REQUIRED` | `memberId` 헤더가 없다 |
| 404 | `ORDER_NOT_FOUND` | 주문이 없거나 내 주문이 아니다. 두 경우를 구분해 알려 주지 않는다 |

```json
{
  "detail": "주문을 찾을 수 없습니다.",
  "instance": "/orders/5001",
  "status": 404,
  "title": "Not Found",
  "code": "ORDER_NOT_FOUND"
}
```

## 주문 내역 조회: `GET /orders`

내 주문을 최신순으로 돌려준다. 로그인한 회원이 부른다. MVP에 넣는다. (Q26)

규칙: [주문 내역](spec.md#6-장바구니와-조회-규칙)

**요청 헤더**

| 이름 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `memberId` | 정수 | 필수 | 요청한 회원. 임시 헤더 (Q14) |

**쿼리 파라미터**

| 이름 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `page` | 정수 | 선택 | 쪽 번호. 0부터 센다. 기본 0, 최대 1,000,000 |
| `size` | 정수 | 선택 | 한 쪽의 개수. 1~100, 기본 20 |

**성공 응답:** 200. 실패하거나 환불한 주문도 상태와 함께 나온다. 주문이 없으면 `items`가 빈 배열이다. 목록을 감싸는 모양은 팀에서 정하기 전의 초안이다. (Q12)

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `items` | 배열 | 불가 | 이 쪽의 주문. 하나의 모양은 [주문 응답](#주문-응답)과 같다 |
| `page` | 숫자 | 불가 | 쪽 번호. 0부터 센다 |
| `size` | 숫자 | 불가 | 한 쪽의 개수 |
| `totalElements` | 숫자 | 불가 | 전체 주문 수 |
| `totalPages` | 숫자 | 불가 | 전체 쪽 수 |

**오류 응답**

| 상태 | `code` | 언제 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `page`나 `size`가 범위를 벗어났다 |
| 400 | `BAD_REQUEST` | `memberId`나 `page`, `size`가 숫자가 아니다 |
| 401 | `LOGIN_REQUIRED` | `memberId` 헤더가 없다 |

## 회차 환불 요청: `POST /orders/{orderId}/refunds`

읽지 않은 회차를 환불해 달라고 요청한다. 한 번에 여러 회차를 담을 수 있다. (Q40) 로그인한 회원이 부른다. 경로와 요청, 응답의 모양은 결제 담당의 확인이 남았다. (Q6)

규칙: [환불 요청](spec.md#외부-이벤트-기록과-환불-요청), [결제의 환불 절차](../payment/spec.md#7-회차-환불)

**요청 헤더**

| 이름 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `memberId` | 정수 | 필수 | 요청한 회원. 임시 헤더 (Q14) |

**경로 변수**

| 이름 | 자료형 | 설명 |
|---|---|---|
| `orderId` | 정수 | 주문 식별자 |

**요청 본문**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `orderItemIds` | 정수 배열 | 필수 | 환불할 주문 항목. 1개 이상 50개 이하, 중복 불가 |

금액은 받지 않는다. 회차 단위로 전액만 환불한다.

```json
{ "orderItemIds": [9001, 9002] }
```

**성공 응답:** 200. 요청을 처리했다는 뜻이고 모든 회차가 환불됐다는 뜻이 아니다. 회차마다 `status`를 봐야 한다. 이미 읽은 회차도 오류가 아니라 200에 `FAILED`다. (Q41)

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `refunds` | 배열 | 불가 | 요청한 순서대로 회차마다 하나 |
| `refunds[].refundId` | 정수 | 불가 | 환불 식별자 |
| `refunds[].orderItemId` | 정수 | 불가 | 주문 항목 |
| `refunds[].amount` | 숫자 | 불가 | 돌려줄 금액. 항목의 `price`와 같다 |
| `refunds[].status` | 문자열 | 불가 | 환불 상태. 아래 표 |

| `status` | 뜻 | 항목의 `status` |
|---|---|---|
| `REQUESTED` | 열람 정지나 PG의 답을 기다리는 중 | `PAID` |
| `UNKNOWN` | PG가 답하지 않아 결과를 확인하는 중 | `PAID` |
| `COMPLETED` | 돈을 돌려줬다 | `REFUNDED` |
| `FAILED` | 이미 읽었거나 PG가 거절했다 | `PAID` |

```json
{
  "refunds": [
    {
      "refundId": 8001,
      "orderItemId": 9001,
      "amount": 700.00,
      "status": "COMPLETED"
    },
    {
      "refundId": 8002,
      "orderItemId": 9002,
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
| 400 | `BAD_REQUEST` | 본문이 JSON이 아니거나 식별자가 숫자가 아니다 |
| 401 | `LOGIN_REQUIRED` | `memberId` 헤더가 없다 |
| 404 | `ORDER_NOT_FOUND` | 주문이 없거나 내 주문이 아니다 |
| 404 | `ORDER_ITEM_NOT_FOUND` | 그 주문에 없는 항목이 있다 |
| 409 | `ORDER_ITEM_NOT_REFUNDABLE` | `PAID`가 아닌 항목이 있다. 결제되지 않았거나 이미 환불됐다 |
| 409 | `REFUND_PERIOD_EXPIRED` | 결제 후 72시간이 지난 항목이 있다 |

어느 항목 때문에 거절됐는지는 알려 주지 않는다. 주문 생성과 같은 방식이다. (Q38)

환불을 시작한 뒤 예상하지 못한 오류가 나면 500이고, 앞 회차의 환불은 끝났을 수 있다. 화면은 [주문 조회](#주문-조회-get-ordersorderid)로 항목의 상태를 다시 확인한다.

**다시 보내면:** 이미 환불이 끝난 회차가 섞여 있으면 409 `ORDER_ITEM_NOT_REFUNDABLE`이다. 처리 중인 회차는 결제가 새로 시작하지 않고 지금 상태를 돌려주도록 제안한다. `FAILED`인 회차를 다시 시작할지는 미정이다. (Q4) 결과를 확인할 때는 다시 요청하지 말고 [환불 조회](../payment/api.md#환불-조회-get-ordersorderidrefunds)를 쓴다. 이 API는 아직 없다.

## 오류 코드 모음

주문이 새로 만드는 코드는 `OrderErrorCode`에 둔다. 한 번 내보낸 이름은 바꾸지 않는다. (팀)

| 코드 | 상태 | 두는 곳 | 내는 API |
|---|---|---|---|
| `BAD_REQUEST` | 400 | `common`이 자동으로 붙인다 | 모두 |
| `VALIDATION_FAILED` | 400 | `common` | 장바구니 담기, 주문 생성, 주문 내역 조회, 환불 요청 |
| `LOGIN_REQUIRED` | 401 | `common` | 모두 |
| `ORDER_NOT_FOUND` | 404 | `OrderErrorCode` | 주문 조회, 환불 요청 |
| `ORDER_ITEM_NOT_FOUND` | 404 | `OrderErrorCode` | 환불 요청 |
| `CART_ITEM_DUPLICATED` | 409 | `OrderErrorCode` | 장바구니 담기 |
| `UNIT_NOT_FOR_SALE` | 409 | `OrderErrorCode` | 주문 생성 |
| `UNIT_ALREADY_RENTED` | 409 | `OrderErrorCode` | 주문 생성 |
| `ORDER_PAYMENT_IN_PROGRESS` | 409 | `OrderErrorCode` | 주문 생성 |
| `ORDER_STATUS_CONFLICT` | 409 | `OrderErrorCode` | 아직 없음. 결제 결과가 주문 상태와 맞지 않을 때 주문이 결제에 알린다. 응답으로 나갈지는 결제가 정한다 (Q24) |
| `ORDER_ITEM_NOT_REFUNDABLE` | 409 | `OrderErrorCode` | 환불 요청 |
| `REFUND_PERIOD_EXPIRED` | 409 | `OrderErrorCode` | 환불 요청 |
