# 주문·결제의 결정 상태와 미정 사항

기준일 2026-12-30. 이 폴더의 문서에 나오는 Q번호는 이 문서를 가리킨다. 정해지면 여기와 해당 문서를 함께 고친다. 번호는 다시 쓰지 않는다.

"주문·결제 설계안"은 주문·결제 담당자끼리 정리한 안이다. 이 폴더의 문서는 그 안을 바탕으로 한다.

## 결정 상태

| 내용 | 상태 |
|---|---|
| 주문과 결제를 `order-service`와 DB 하나로 통합한다 ([이유](order/spec.md#주문과-결제를-한-서비스에-두는-이유)) | 팀 채택 |
| 주문·결제 테이블 목록 (Q2) | 팀 확인. 그 뒤 `rental_entitlement`를 뺐다 |
| 음악 소장은 이번 MVP에서 뺀다 (Q3) | 팀 확인 |
| 이번 주문은 회차 대여만 판다 | 팀 확인 |
| 대여 이용권의 원본은 `order-service`가 관리하고 `content-service`는 이벤트로 사본을 갖는다 (Q15) | 주문 담당과 소설 담당이 합의함 |
| 환불할 때 `content-service`의 API로 열람을 멈춘 뒤에만 돈을 돌려준다 (Q30) | 제안. 소설 쪽 초안과 같다 |
| 주문은 결제를 직접 호출하고, 결제는 결과를 Spring Event로 주문에 알린다. 의존은 `order → payment` 한 방향이다 ([주문 spec.md](order/spec.md#7-결제-패키지와의-계약) 7장) | 주문 담당이 정함. 결제 담당 확인 전 |
| 환불 요청 접수와 `outbox_event` 기록은 주문 패키지가 맡는다 | 제안. 결제 담당 확인 전 |
| 모든 테이블을 기본 스키마에 두고 경계는 패키지로 지킨다 | 제안 |
| 환불이 완료될 때까지 같은 회차의 재대여를 막는다 | 제안 |
| PG 웹훅은 받지 않고 승인 응답과 조회로 확정한다 | 제안 |
| 카드 전액 또는 예치금 전액으로만 낸다. 포인트는 예치금 결제에서만 쓴다 | 제안 |
| 지갑은 잔액 컬럼 두 개로 두고 조건부 업데이트로 차감한다 | 제안 |
| PG를 부르기 전에 `APPROVING`으로 바꿔 커밋한다 | 제안 |
| 환불할 수 있는 기간은 결제 후 72시간이다 | 정산 담당이 [확정된 값으로 알렸고](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/79#issuecomment-8171686254) 주문 담당이 확인했다 |
| 읽지 않은 회차만 환불하고 충전은 환불하지 않는다 | 제안 |

"제안"은 바뀔 수 있다. "팀 확인"은 2026-12-28에 주문 담당이 결제·정산 담당(Q2)과 음악 담당(회차 대여만 파는 것, Q3)에게 확인한 것이며, [이슈 56의 댓글](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/56#issuecomment-8141602643)에 기록돼 있다.

## 정한 것

| 번호 | 정한 내용 | 남은 일 |
|---|---|---|
| Q1 | 회차의 영문 이름은 `Unit`이다. 팀 README의 `units`, 게이트웨이의 `/units/**`와 같다 | 없음 |
| Q2 | 주문·결제 테이블은 `cart_item`, `orders`, `order_item`, `rental_entitlement`, `payment`, `refund`, `wallet`, `wallet_history`, `payment_history`, `outbox_event` 10개다. 이름은 단수형이고, 단수형이 SQL 예약어인 `orders`만 복수형이다 | `rental_entitlement`는 PR 83에서 지웠다가 다시 만들기로 했다 (Q15). 결제 쪽 5개와 `rental_entitlement`, 주문이 갖는 `outbox_event`는 아직 만들지 않았다 |
| Q3 | 음악 소장은 이번 MVP에서 뺀다 | 음악의 재생 자격에는 구매(`PURCHASE`) 출처가 이미 있고 `permanent_entitlements`를 가리킨다. 이번에는 연동하지 않는다 |
| Q29 | 회차 가격은 회차마다 다를 수 있고 대여 시간은 모든 회차가 같다. 현재 가격은 `content-service`가 회차 정보와 함께 갖고, `order-service`는 주문할 때 조회해 `order_item`에 복사한다. 2026-12-28에 주문 담당이 정했다 | [소설 계획 v2](../../content-service/src/main/resources/docs/novel/PLAN-v2.md)의 ND-07이 같은 내용이다. 조회 API는 [PR 168](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/168)에서 만들었다 |
| Q15 | 대여 이용권(`rental_entitlement`)의 원본은 `order-service`에 둔다. `content-service`는 이벤트로 받은 사본(`novel_reading_eligibility`)으로 열람을 확인하고 첫 열람을 기록한다. 주문의 `first_read_at`은 화면 안내용 사본이다. 주문에 장애가 나도 이미 빌린 회차를 읽을 수 있다. 2026-12-28에 소설 담당과 합의했다. 앞서 `content-service`로 옮기기로 했던 것(PR 83, PR 84)을 되돌린 것이다 | 이용권 테이블은 [이슈 91](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/91)에서 다시 만든다. 이벤트와 API의 모양을 맞춘다 (Q30~Q35) |
| Q16 | 대여 중이거나 무료인 회차도 장바구니에 담긴다. 주문할 때 거절한다. 2026-12-29에 주문 담당이 정했다 | 없음 |
| Q36 | 장바구니 응답은 `unitId`와 담은 시각만 준다. 회차 제목과 현재 가격은 넣지 않는다. 2026-12-29에 주문 담당이 정했다 | `content-service`에 회차 조회 API가 생기면 필드를 더할지 다시 본다 |
| Q37 | 없는 회차인지 확인하지 않고 담는다. 주문할 때 `UNIT_NOT_FOR_SALE`로 거절한다. 2026-12-29에 주문 담당이 정했다 | 없음 |
| Q42 | 장바구니에 담는 회차 수는 지금은 제한하지 않는다. 한 주문은 최대 50개다 (Q13). 2026-12-30에 주문 담당이 정했다 | 제한이 필요해지면 담을 때 개수를 세는 검사부터 넣는다. 동시에 담으면 상한을 조금 넘을 수 있다. 정확히 지켜야 하면 회원 단위의 잠금이 필요하다 |
| Q11 | `order_no`는 한국 날짜와 무작위 8자리다. 예: `20261229-7K3M9QXT`. 숫자와 대문자를 쓰고 헷갈리는 `I`, `L`, `O`, `U`는 뺀다. 2026-12-29에 주문 담당이 정했다 | 없음 |
| Q10 | 대여 시간은 72시간이고 모든 회차가 같다. 값은 config-server의 `content.novel.rental-duration`에 두고 `content-service`가 `durationSeconds`(초)로 준다. 2026-12-30에 소설 담당이 정했다 | 없음 |
| Q13 | 한 주문의 회차는 최대 50개다. 2026-12-29에 주문 담당이 정했다 | 없음 |
| Q26 | 주문 내역 조회를 MVP에 넣는다. 2026-12-29에 주문 담당이 정했다 | 목록 응답의 모양은 초안이다 (Q12) |
| Q38 | 여러 회차 가운데 일부 때문에 주문을 거절할 때 어느 회차인지 알려 주지 않는다. 2026-12-29에 주문 담당이 정했다 | 알려 주려면 공통 오류 형식에 담을 자리를 팀과 정해야 한다 |
| Q39 | 주문할 때 `content-service`가 답하지 않거나 약속과 다른 값을 답하면 503 `UNIT_LOOKUP_FAILED`로 답한다. 공통 `ErrorCategory`에 `UNAVAILABLE`을 더했다. 2026-12-30에 [PR 132](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/132)의 리뷰에서 승인받아 `dev`에 들어갔다 | 없음 |
| Q5 | 예치금 환불은 `RefundCompleted`만 보낸다. 정산이 보류 없이 완료만 받아도 안에서 보류를 걸고 바로 배분을 무효로 바꾼다. 2026-12-29에 [정산 담당이 답했다](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/79#issuecomment-8171686254) | 정산의 구현이 남았다. 그전에는 정산 API가 404를 준다 |
| Q27 | 정산에는 `outbox_event`를 거쳐 Kafka 이벤트로 보낸다. Kafka가 들어오기 전에 정산의 API를 따로 호출하지 않는다. 포인트로 낸 금액도 배분 기준액에 넣는다. 이벤트의 `price`는 결제 수단과 상관없이 회차 가격 전액이다. 2026-12-29에 주문 담당이 정했다 | `outbox_event`와 Kafka는 [이슈 91](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/91)에서 만든다. Kafka를 쓸 곳과 토픽은 [이슈 118](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/118)에서 먼저 정의한다. 그전에는 확정된 매출이 정산에 가지 않는다. 정산은 Kafka가 들어오면 이벤트 수신을 더한다 |
| Q21 | 정산에 보내는 `PaymentConfirmed`에는 `paymentId`, `approvedAt`, 회차별 `orderItemId`·`creatorId`·`price`를 담는다. `memberId`, `orderId`, 매출 유형(`revenueSourceType`)은 담지 않는다. 결제 확정과 환불 이벤트의 Kafka 키는 `paymentId`다. 배분이 없으면 정산이 이벤트를 버리지 않고 다시 시도한다. 2026-12-30에 [정산 담당이 동의했다](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/161#issuecomment-8207731981). 환불 이벤트 세 개의 항목은 [앞서 충분하다고 답했다](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/79#issuecomment-8171686254) | 결제의 `paymentId`를 Long으로 바꿔야 한다. 저장과 전송은 `outbox_event`가 생긴 뒤에 한다. 매출 종류가 늘어나면 정산이 항목 추가를 요청한다 |
| Q40 | 독자는 환불 요청 한 번에 여러 회차를 담을 수 있다. 주문은 회차마다 `requestRefund`를 한 번씩 호출하고, 환불 행과 정산에 보내는 이벤트도 회차마다 하나다. 2026-12-29에 주문 담당이 정했다 | 요청 API의 경로와 모양은 Q6, 일부만 환불할 수 있을 때는 Q41이다 |

## 충돌

| 번호 | 내용 | 누구와 |
|---|---|---|
| Q4 | **환불을 거절당한 뒤 다시 요청할 때.** 설계안은 같은 `refund` 행을 다시 써서 `refundId`가 같다. 정산은 [그래도 된다고 답했다](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/79#issuecomment-8171686254). 유니크를 `(allocation_id, source_key)`로 바꿨고, 풀렸던 보류를 다시 거는 기능은 [PR 113](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/pull/113)에 있다. 남은 것은 두 가지다. 행을 다시 쓸지 결제 담당이 확인해야 한다. 늦게 온 첫 번째 `RefundRejected`가 두 번째 보류를 풀지 않도록 같은 환불의 이벤트 순서를 지키는 방법도 정해야 한다 | 결제, 정산 |

## 미정

"언제까지"의 단계는 [주문 spec.md](order/spec.md#11-구현-순서) 11장의 구현 순서다. 비어 있으면 시점을 정하지 않았다.

| 번호 | 정할 것 | 누구와 | 임시 | 언제까지 |
|---|---|---|---|---|
| Q6 | 결제·충전·환불·지갑의 API, 오류 코드, 인수 조건 | 결제 | 없음 | |
| Q7 | 충전액 5%와 환불에서 포인트의 원 미만 처리. `point_balance`는 정수다 | 결제 | 없음 | |
| Q8 | `payment_key`의 암호화 방식. 결과가 매번 달라지면 유니크가 중복을 막지 못한다 | 결제 | 없음 | |
| Q9 | 대여 기간이 끝난 미열람 회차도 결제 후 72시간 안이면 환불하는지. 대여 시간이 72시간(Q10)이라 지금은 이런 회차가 생기지 않는다. 대여 시간을 72시간보다 줄이면 정해야 한다. 환불한다면 기간이 끝난 회차의 열람 정지 요청에도 `content-service`가 읽었는지 답해야 한다 | 결제, 콘텐츠(소설) | 없음 | 6단계 전 |
| Q12 | 목록 응답의 모양 (이슈 39) | 팀 | 쪽을 나누는 목록은 `items`, `page`(0부터), `size`, `totalElements`, `totalPages`로 감싸고, 나누지 않는 목록은 배열을 그대로 준다. `size`는 기본 20, 최대 100이다. 주문 담당의 초안이고 주문 내역(`GET /me/orders`)이 이 모양을 쓴다 | 실제 연동 전 |
| Q14 | 로그인 헤더의 이름과 값 (이슈 39) | user-service | `memberId` 헤더. 제안: 값은 `users`의 id(Long)로 하고, 게이트웨이가 밖에서 온 값을 지운 뒤 로그인을 확인해 직접 채운다 | 실제 연동 전 |
| Q17 | 지금 읽을 수 있는 회차의 목록을 어디서 보여 줄지. 이용권의 원본은 주문에 있고, 환불 중이라 멈춘 회차와 첫 열람은 `content-service`가 안다 | 콘텐츠(소설) | 없음 | 실제 연동 전 |
| Q18 | 결제 만료 30분(임의 값)과 PG 인증 유효 시간, PG 조회 주기와 `APPROVING` 대기 시간 | 결제 | 30분. 조회 주기는 없음 | |
| Q19 | 포인트 지급률 5%(임의 값). 만료가 없어 미사용 포인트가 계속 쌓이는 것을 팀이 아는지 | 팀 | 5%, 만료 없음 | |
| Q20 | 충전 캐시를 환불하지 않는 것이 법적으로 가능한지 (전자상거래법 청약철회) | 팀 | 환불하지 않는다 | |
| Q22 | 아웃박스 릴레이를 폴링으로 할지 CDC로 할지 | 콘텐츠(소설) | [이슈 91](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/91)의 계획은 폴링이다 | |
| Q23 | 결제 테이블과 `outbox_event`에서 NULL 허용이 적혀 있지 않은 컬럼. 나머지 주문 테이블은 PR 75에서 정했다 | 결제. `outbox_event`는 직접 | [결제 erd.md](payment/erd.md#컬럼)와 [주문 erd.md](order/erd.md#컬럼)에 "미정"으로 표시 | 각 테이블을 만들기 전 |
| Q24 | PG 승인 뒤 주문이 이미 `FAILED`라 결제 확정이 롤백됐을 때, 승인된 돈을 어떻게 처리하는지 | 결제 | 없음 | |
| Q25 | 결제 이력에 최초 `READY`를 남기는지, `reason`을 코드 값으로 둘지 | 결제 | 없음 | |
| Q28 | 아웃박스 테이블 이름. 설계안은 `outbox_event`, 팀 README는 `outbox_events`다 | 팀 | `outbox_event` | 4단계 전 |
| Q30 | 환불할 때 열람을 멈추는 API. 소설 쪽 초안은 `POST /internal/contents/rentals/{rentalEntitlementId}/suspend`다. "멈춤", "이미 읽음", "열람 자격 없음"을 구분해 답하고, 다시 부르면 같은 결과를 돌려주도록 요청한다 | 콘텐츠(소설) | 가짜 구현 | 6단계 전 |
| Q31 | 정지 요청에 답이 없을 때 얼마나 자주, 언제까지 다시 보내는지. 정지가 끝났는지를 `refund`에 어떻게 구분해 저장하는지 | 결제 | 돈을 돌려주지 않고 `REQUESTED`로 둔다 | 결제 테이블을 만들기 전 |
| Q32 | `EntitlementGranted`, `EntitlementRestored`, `EntitlementRevoked`에 담을 값과 토픽, 형식. 제안은 [결제 spec.md](payment/spec.md#9-다른-서비스에-보내는-이벤트) 9장. 회원 식별자는 `memberId`로 적는다 | 콘텐츠(소설) | 9장의 항목 | 4단계 전 |
| Q33 | 결제 직후 이벤트가 오지 않았고 주문의 이용권 조회도 답하지 않을 때 독자에게 무엇을 보여 줄지 | 콘텐츠(소설), 화면 | 없음 | 실제 연동 전 |
| Q34 | `content-service`에 열람 자격이 생기기 전에 환불을 요청할 때. 제안: 잠시 뒤 다시 요청하게 하고 돈은 돌려주지 않는다. 이때 만든 `REQUESTED` 환불을 어떻게 끝낼지도 정한다 | 결제, 콘텐츠(소설) | 없음 | 6단계 전 |
| Q35 | PG가 환불을 거절해 `EntitlementRestored`로 열람을 되돌릴 때, 멈춰서 읽지 못한 시간을 더해 줄지 | 콘텐츠(소설) | 더해 주지 않는다 | 6단계 전 |
| Q41 | 한 번에 요청한 회차 가운데 일부만 환불할 수 있을 때 전체를 거절할지, 되는 회차만 환불할지. 회차마다 결과가 다를 때 응답에 어떻게 담을지 | 결제 | 없음 | 6단계 전 |

## 설계하면서 고른 것

자료마다 달라서 한쪽을 고른 내용이다. 다시 논의할 때 참고한다.

| 내용 | 고른 쪽 | 고르지 않은 쪽 |
|---|---|---|
| 같은 회차의 `PENDING` 주문이 이미 있을 때 | 구성과 가격이 같으면 기존 주문을 돌려주고, 다르면 결제가 `READY`일 때 교체한다 | 항상 거절한다 (이전 유즈케이스 초안) |
| 시각 자료형 | `timestamptz` | `timestamp` |
| 환불 중인 회차의 재대여 | 환불이 완료된 뒤 허용한다 | 열람을 멈추면 바로 허용한다 |
| 주문과 결제 패키지의 연동 | 주문은 결제를 직접 호출하고 결제는 Spring Event로 알린다. 결제가 주문을 몰라도 돼서 담당자별로 나눠 개발하기 쉽다 | 결제가 주문의 메서드를 직접 호출한다 (이전 안). 양쪽 모두 이벤트로 하면 순환 의존이 생긴다 |
| 결제 방식과 지갑 | 카드 전액 또는 예치금 전액, 잔액 컬럼 두 개 | 혼합 결제, 충전 건별 잔액(`wallet_lot`), 결제 상태 `EXPIRED`, 이용권 상태 컬럼, 충전 취소 |
