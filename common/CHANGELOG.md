# common 변경 기록

`common`을 고치는 PR은 같은 PR에서 `build.gradle.kts`의 버전을 올리고 여기에 적는다.

- MAJOR: 쓰는 서비스가 코드를 고쳐야 한다
- MINOR: 새로 더하기만 했다
- PATCH: 쓰는 서비스가 달라질 것이 없다

## 0.7.0 (2026-12-31)

- `NovelPriceLimits`를 더했다. 소설 회차의 대여 가격 한도(100~1,000원)이고 할인하기 전의 가격이다. content-service가 가격을 만들 때 쓴다.

## 0.6.0 (2026-12-30)

- Kafka 이벤트의 토픽, 종류, 공통 모양, 본문을 `event`에 더했다. `PaymentConfirmed`는 order-service에 있던 것을 옮겼다.

## 0.5.0 (2026-12-30)

- `MessageFailureKind.RETRY`를 더했다. 먼저 와야 할 요청이 아직 오지 않아 잠시 뒤 다시 시도하면 되는 업무 오류에 쓴다. 기본값은 그대로 `REJECTED`다. (#196)

## 0.4.0 (2026-12-30)

- `Amounts.INTEGER_DIGITS`(17)를 더했다. 요청 금액의 자릿수를 검증하는 `@Digits`에 쓴다.
- `TimeZones.KOREA`(`Asia/Seoul`)를 더했다. 주문번호의 날짜와 정산 월이 같은 시간대를 쓴다.

## 0.3.0 (2026-12-30)

- 메시지 처리 오류의 구분 `MessageFailureKind`(`DUPLICATE`, `REJECTED`)와 `ErrorCode.messageFailureKind()`를 더했다. 기본값은 `REJECTED`라서 이미 처리된 중복을 뜻하는 오류 코드만 `DUPLICATE`로 재정의한다. (#174)

## 0.2.0 (2026-12-30)

- `ErrorCategory.UNAVAILABLE`을 더했다. 필요한 다른 서비스가 답하지 못할 때 쓰고 503으로 답한다. (#132)

## 0.1.0 (2026-12-30)

- `OrderLimits.MAX_UNITS`를 더했다. 한 주문에 담을 수 있는 회차 수(50)이고, 회차 조회 API도 이 값을 쓴다.

## 0.0.1

- 처음 버전. 오류 코드와 오류 응답(`error`, `web`), 금액의 자릿수(`money.Amounts`), `id.UuidV7`이 있다.
