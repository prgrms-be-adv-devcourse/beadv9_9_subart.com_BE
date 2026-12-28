# 주문 API

기준일 2026-12-28. **요청과 응답 모양은 모두 제안이고 아직 구현하지 않았다.** 규칙은 [spec.md](spec.md)에, 미정(Q번호)은 [open-questions.md](../open-questions.md)에 있다.

## 공통

- 경로는 게이트웨이의 기존 라우트(`/me/cart/**`, `/me/orders/**`, `/orders/**`)에 맞췄다.
- 성공 응답은 감싸지 않고 그대로 돌려준다. 오류는 `common`의 Problem Details로 내려간다. (팀)
- 회원은 임시로 `memberId` 헤더(UUID)로 받는다. 없으면 401 `LOGIN_REQUIRED`다. (Q14)

## 목록

| 메서드·경로 | 요청 | 성공 |
|---|---|---|
| `GET /me/cart` | | 200, 항목 배열 |
| `POST /me/cart/items` | `{ "unitId" }` | 201, 담은 항목 |
| `DELETE /me/cart/items/{unitId}` | | 204. 없어도 204 |
| `POST /orders` | `{ "unitIds": [] }` | 새 주문 201, 기존 주문을 돌려주면 200 |
| `GET /orders/{orderId}` | | 200, 주문과 항목 |
| `GET /me/orders` | 쪽 나누기는 미정 (Q12) | 200, 최신순 |

아직 정하지 않은 API:

- 이용권 회수. `content-service`가 제공하고 환불할 때 `order-service`가 부른다 (Q30)
- 결제, 충전, 환불, 지갑 (Q6). 정해지면 `docs/payment/api.md`를 만든다.

## 주문 응답

```json
{
  "orderId": "uuid",
  "orderNo": "형식 미정 (Q11)",
  "status": "PENDING",
  "totalAmount": 1400.00,
  "createdAt": "2026-12-27T10:00:00Z",
  "items": [
    { "orderItemId": "uuid", "unitId": "uuid", "price": 700.00, "status": "PENDING", "rentalEndsAt": null }
  ]
}
```

`rentalEndsAt`은 `order_item.ends_at`이다. 결제가 확정되기 전에는 `null`이다. 이 시각이 남았어도 환불 중이거나 환불된 회차는 읽을 수 없으므로, 읽을 수 있는지는 `content-service`가 판단한다.

지금 읽을 수 있는 회차의 목록과 회차 열람은 `content-service`의 API로 제공하는 것을 제안한다. (Q17)

## 오류 코드

`OrderErrorCode`에 둔다. 한 번 내보낸 이름은 바꾸지 않는다. (팀)

| 코드 | 상태 | 언제 |
|---|---|---|
| `VALIDATION_FAILED` | 400 | `unitIds`가 비었거나 중복이 있거나 상한(미정 Q13)을 넘는다 (`common`) |
| `LOGIN_REQUIRED` | 401 | 회원 헤더가 없다 (`common`) |
| `ORDER_NOT_FOUND` | 404 | 주문이 없거나 **내 주문이 아니다**. 남의 주문이 있다는 사실을 알리지 않는다 |
| `UNIT_NOT_FOR_SALE` | 409 | 없거나 팔지 않는 회차가 있다 |
| `CART_ITEM_DUPLICATED` | 409 | 이미 담은 회차다 |
| `UNIT_ALREADY_RENTED` | 409 | 대여 중이거나 환불 처리 중인 회차가 있다 |
| `ORDER_PAYMENT_IN_PROGRESS` | 409 | 겹치는 주문의 결제를 확인하는 중이다 |
