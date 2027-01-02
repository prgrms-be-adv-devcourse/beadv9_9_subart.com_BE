# 결제 유즈케이스

독자가 캐시를 충전하고, 회차 값을 내고, 환불받는 흐름이다. 설계에 참여하지 않은 팀원이 전체를 빠르게 이해하도록 만들었다.

기준일 2026-12-29. 주문·결제 담당자끼리 정리한 안이고 아직 구현 전이다. 이 문서에는 흐름만 있다. 조건과 예외의 정확한 규칙은 각 유즈케이스의 "규칙" 링크를 따른다. 주문이 만들어지기까지는 [주문 usecases.md](../order/usecases.md)에 있다.

## 한눈에 보기

| 유즈케이스 | 누가 | 결과 |
|---|---|---|
| [결제 1. 캐시 충전](#결제-1-캐시-충전) | 독자 | 캐시와 보너스 포인트가 늘어난다 |
| [결제 2. 예치금으로 회차 결제](#결제-2-예치금으로-회차-결제) | 독자 | 주문 `PAID`, 이용권 생성 |
| [결제 3. 카드로 회차 결제](#결제-3-카드로-회차-결제) | 독자 | 주문 `PAID`, 이용권 생성 |
| [결제 4. 끝나지 않은 결제 정리](#결제-4-끝나지-않은-결제-정리) | 시스템 | 만료하거나 PG에 물어 확정한다 |
| [결제 5. 회차 환불](#결제-5-회차-환불) | 독자 | 항목 `REFUNDED`, 낸 곳으로 환불 |
| [결제 6. 잔액과 이용 내역 조회](#결제-6-잔액과-이용-내역-조회) | 독자 | 캐시와 포인트의 잔액과 변동을 본다 |

결제 방법은 둘 중 하나다. 섞어 쓸 수 없다.

- **카드:** PG로 전액을 낸다.
- **예치금:** 충전해 둔 캐시와 포인트로 전액을 낸다.

그림의 "주문"과 "결제"는 `order-service` 안의 두 패키지다. 결제는 결과를 Spring Event(내부 이벤트)로 주문에 알리고, 콘텐츠와 정산에 보내는 이벤트는 주문이 기록한다. API 경로는 아직 정하지 않아 적지 않았다. (Q6)

**정산에는 이벤트로 알린다.** 결제 확정은 Kafka로 보내고, 환불 이벤트는 아직 보내지 않는다. (Q27) 그림에서는 이벤트를 점선으로 그렸다. `content-service`와 주고받는 방식은 소설 담당과 맞추기 전의 제안이다.

## 결제 1. 캐시 충전

카드로 캐시를 충전하면 보너스 포인트가 함께 쌓인다.

```mermaid
sequenceDiagram
    actor R as 독자
    participant P as 결제
    participant G as PG
    R->>P: 충전 요청 (멱등키)
    Note over P: 결제 READY. 같은 키면 기존 결제를 돌려준다
    P-->>R: 결제 정보
    R->>G: 카드 인증
    R->>P: 승인 요청
    Note over P: 주문번호와 금액 확인, READY → APPROVING
    P->>G: 승인
    alt 승인
        G-->>P: 성공
        Note over P: 결제 CONFIRMED, 캐시와 포인트 증가, 이력 저장
        P-->>R: 충전 완료
    else 거절
        G-->>P: 거절
        Note over P: 결제 FAILED, 잔액은 그대로
        P-->>R: 충전 실패
    else 응답 없음
        Note over P: 결제 UNKNOWN. 결제 4에서 확정한다
    end
```

충전은 매출이 아니라서 정산에 알리지 않는다. 충전한 돈은 환불하지 않는 안이며, 법적으로 가능한지는 확인이 필요하다. (Q20)

- 규칙: [캐시 충전](spec.md#5-캐시-충전)
- 미정: 보너스 비율(Q19), 원 미만 처리(Q7)

## 결제 2. 예치금으로 회차 결제

사용할 포인트를 독자가 입력하고 나머지는 캐시로 낸다. PG를 거치지 않아 바로 끝난다.

```mermaid
sequenceDiagram
    actor R as 독자
    participant P as 결제
    participant O as 주문
    participant S as 콘텐츠, 정산
    Note over R,O: 주문 PENDING, 결제 READY
    R->>P: 예치금 결제 (사용할 포인트)
    alt 포인트를 너무 많이 입력했거나, 캐시가 모자라거나, 이미 처리된 결제
        P-->>R: 거절 (캐시가 모자라면 충전 안내)
    else 낼 수 있음
        rect rgba(128, 128, 128, 0.15)
            Note over P,O: 한 트랜잭션
            Note over P: 결제 CONFIRMED, 포인트와 캐시 차감, 이력 저장
            P->>O: 결제 확정 (내부 이벤트)
            Note over O: 주문 PAID, 이용권 생성, 장바구니 정리, 보낼 이벤트 저장
        end
        P-->>R: 대여 완료
        O--)S: 결제 확정, 이용권 생성 이벤트
    end
```

예를 들어 700원 회차에 포인트 300을 쓰면 캐시 400이 빠진다.

- 규칙: [예치금으로 회차 결제](spec.md#4-예치금으로-회차-결제)

## 결제 3. 카드로 회차 결제

PG로 전액을 낸다. 여러 회차를 한 번에 결제할 수 있다.

```mermaid
sequenceDiagram
    actor R as 독자
    participant P as 결제
    participant O as 주문
    participant G as PG
    participant S as 콘텐츠, 정산
    Note over R,O: 주문 PENDING, 결제 READY
    R->>G: 카드 인증
    R->>P: 승인 요청
    Note over P: 주문번호와 금액 확인, READY → APPROVING
    P->>G: 승인
    alt 승인
        G-->>P: 성공
        rect rgba(128, 128, 128, 0.15)
            Note over P,O: 한 트랜잭션
            Note over P: 결제 CONFIRMED
            P->>O: 결제 확정 (내부 이벤트)
            Note over O: 주문 PAID, 이용권 생성, 장바구니 정리, 보낼 이벤트 저장
        end
        P-->>R: 대여 완료
        O--)S: 결제 확정, 이용권 생성 이벤트
    else 거절
        G-->>P: 거절
        Note over P: 결제 FAILED
        P->>O: 결제 실패 (내부 이벤트)
        Note over O: 주문 FAILED, 항목 CANCELED
        P-->>R: 결제 실패
    else 응답 없음
        Note over P,O: 결제 UNKNOWN, 주문은 PENDING. 결제 4에서 확정한다
    end
```

`APPROVING`을 먼저 저장하는 것은 승인 요청이 두 번 나가지 않게 하기 위해서다. 결제 확정과 이용권 생성, 이벤트 저장을 묶는 것은 돈만 빠지고 이용권이 없는 상태를 남기지 않기 위해서다. `content-service`는 이벤트를 받아 열람 자격을 만든다. ([주문 4](../order/usecases.md#주문-4-회차-열람))

- 규칙: [카드로 회차 결제](spec.md#3-카드로-회차-결제)
- 미정: 돈은 나갔는데 주문이 이미 실패한 경우의 처리 (Q24)

## 결제 4. 끝나지 않은 결제 정리

결제창을 닫았거나 PG가 답하지 않은 결제를 시스템이 정리한다.

```mermaid
sequenceDiagram
    participant T as 시스템
    participant P as 결제
    participant O as 주문
    participant G as PG
    T->>P: 남은 결제 확인
    alt READY로 30분이 지남
        Note over P: 결제 FAILED
        P->>O: 결제 실패 (내부 이벤트, 회차 결제일 때)
        Note over O: 주문 FAILED, 항목 CANCELED
    else APPROVING이나 UNKNOWN
        P->>G: 결제 조회
        alt 승인된 결제
            G-->>P: 승인됨
            Note over P,O: 결제 1이나 3의 승인 처리
        else 승인되지 않은 결제
            G-->>P: 승인되지 않음
            Note over P,O: 결제와 주문 실패 처리
        end
    end
```

`APPROVING`과 `UNKNOWN`은 이미 청구됐을 수 있어서 시간이 지나도 만료하지 않는다. 만료된 뒤에는 같은 회차를 다시 주문할 수 있다.

- 규칙: [만료와 결과를 모르는 결제](spec.md#6-만료와-결과를-모르는-결제)
- 미정: 만료 시간 30분이 적절한지, 얼마나 자주 조회할지 (Q18)

## 결제 5. 회차 환불

읽지 않은 회차를 환불한다. 낸 곳으로 돌려준다. 독자는 한 번에 여러 회차를 요청할 수 있고, 아래 그림은 그 가운데 회차 하나의 흐름이다. (Q40)

```mermaid
sequenceDiagram
    actor R as 독자
    participant P as 결제
    participant O as 주문
    participant C as content-service
    participant G as PG
    participant S as 정산
    R->>O: 회차 환불 요청
    alt 본인 항목이 아니거나, 결제 확정이 아니거나, 72시간이 지남
        O-->>R: 거절
    else 환불할 수 있는 항목
        O->>P: 환불 시작
        Note over P: 환불 REQUESTED 저장
        P->>C: 읽지 않았으면 열람 정지
        alt 이미 읽음
            C-->>P: 거절
            Note over P: 환불 FAILED
            P-->>O: 거절됨
            O-->>R: 거절
        else 응답 없음
            Note over P: 돈을 돌려주지 않고 같은 요청을 다시 보낸다
        else 멈춤
            C-->>P: 성공. 이제 읽을 수 없다
            alt 예치금으로 낸 회차
                Note over P: 캐시를 먼저, 그다음 포인트 복원. 환불 COMPLETED
                P->>O: 환불 완료 (내부 이벤트)
                Note over O: 항목 REFUNDED, 이용권 회수, 보낼 이벤트 저장
                O-->>R: 환불 완료
                O--)S: 환불 완료 이벤트
                O--)C: 이용권 회수 이벤트
            else 카드로 낸 회차
                P->>O: 환불 요청됨 (내부 이벤트)
                Note over O: 보낼 이벤트 저장
                O--)S: 환불 요청 이벤트 (지급 보류)
                P->>G: 부분 취소
                alt 성공
                    G-->>P: 성공
                    Note over P: 환불 COMPLETED
                    P->>O: 환불 완료 (내부 이벤트)
                    Note over O: 항목 REFUNDED, 이용권 회수, 보낼 이벤트 저장
                    O-->>R: 환불 완료
                    O--)S: 환불 완료 이벤트
                    O--)C: 이용권 회수 이벤트
                else 거절
                    G-->>P: 거절
                    Note over P: 환불 FAILED
                    P->>O: 환불 거절 (내부 이벤트)
                    Note over O: 보낼 이벤트 저장
                    O-->>R: 환불 실패
                    O--)C: 이용권 복원 이벤트
                    Note over C: 열람을 되돌린다
                    O--)S: 환불 거절 이벤트
                else 응답 없음
                    Note over P: 환불 UNKNOWN. PG에 조회해 확정한다
                end
            end
        end
    end
```

열람을 먼저 멈추고 돈을 돌려준다. 순서가 반대면 환불받은 회차를 읽을 수 있기 때문이다. 환불이 끝날 때까지 같은 회차를 다시 빌릴 수 없고, 완료되면 빌릴 수 있다.

- 규칙: [회차 환불](spec.md#7-회차-환불), [content-service와의 계약](../order/spec.md#8-content-service와의-계약)
- 미정: 열람 정지 API의 모양(Q30), 정지 응답이 계속 없을 때(Q31), 열람 자격이 생기기 전의 환불(Q34), 거절된 뒤 다시 요청할 때(Q4), 기간이 끝난 미열람 회차(Q9), 일부만 환불할 수 있을 때(Q41)

## 결제 6. 잔액과 이용 내역 조회

```mermaid
sequenceDiagram
    actor R as 독자
    participant P as 결제
    R->>P: 내 지갑 조회
    P-->>R: 캐시와 포인트 잔액, 변동 이력
```

- 규칙: [잔액과 이용 내역 조회](spec.md#8-잔액과-이용-내역-조회)

## 상태가 어떻게 바뀌나

```mermaid
stateDiagram-v2
    state "결제" as pay {
        [*] --> READY: 주문 생성, 충전 요청
        READY --> CONFIRMED: 예치금 결제
        READY --> APPROVING: 카드 승인 요청
        READY --> FAILED: 만료, 새 주문으로 교체
        APPROVING --> CONFIRMED: 승인
        APPROVING --> FAILED: 거절
        APPROVING --> UNKNOWN: 응답 없음
        UNKNOWN --> CONFIRMED: 조회 결과 승인
        UNKNOWN --> FAILED: 조회 결과 미승인
    }
```

```mermaid
stateDiagram-v2
    state "환불" as ref {
        [*] --> REQUESTED: 환불 요청
        REQUESTED --> COMPLETED: 열람을 멈추고 돌려줌
        REQUESTED --> FAILED: 이미 읽음, PG 거절
        REQUESTED --> UNKNOWN: PG 응답 없음
        UNKNOWN --> COMPLETED: 조회 결과 성공
        UNKNOWN --> FAILED: 조회 결과 거절
    }
```

자세한 조건은 [상태 전이](spec.md#2-상태-전이)에 있다. 미정 항목(Q번호)은 모두 [open-questions.md](../open-questions.md)에 있다.
