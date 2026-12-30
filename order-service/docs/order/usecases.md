# 주문 유즈케이스

독자가 회차를 골라 빌리고, 읽거나 환불할 때까지의 흐름이다. 설계에 참여하지 않은 팀원이 전체를 빠르게 이해하도록 만들었다.

기준일 2026-12-29. 주문·결제 담당자끼리 정리한 안이고 아직 구현 전이다. 이 문서에는 흐름만 있다. 조건과 예외의 정확한 규칙은 각 유즈케이스의 "규칙" 링크를 따른다.

## 한눈에 보기

```mermaid
flowchart LR
    A["장바구니에 담기"] --> B["주문 생성"]
    B --> C{"결제"}
    C -->|"카드 또는 예치금"| D["주문 확정,<br/>대여 이용권 생성"]
    C -->|"거절, 30분 만료"| X["주문 실패"]
    D -->|"이벤트"| E["회차 열람<br/>(content-service)"]
    D -->|"72시간 이내, 읽지 않음"| F["회차 환불"]
```

| 유즈케이스 | 누가 | 결과 | 문서 |
|---|---|---|---|
| 주문 1. 장바구니 관리 | 독자 | 빌릴 회차를 담고, 보고, 뺀다 | [아래](#주문-1-장바구니-관리) |
| 주문 2. 주문 생성 | 독자 | 주문 `PENDING`, 결제 `READY` | [아래](#주문-2-주문-생성) |
| 주문 3. 주문 내역 조회 | 독자 | 무엇을 언제 얼마에 빌렸는지 본다 | [아래](#주문-3-주문-내역-조회) |
| 주문 4. 회차 열람 | 독자 | `content-service`가 이용권의 사본을 확인하고 본문을 준다 | [아래](#주문-4-회차-열람) |
| 결제 1~6. 충전, 결제, 만료, 환불, 잔액 조회 | 독자, 시스템 | 돈이 움직이고 주문 상태가 확정된다 | [결제 usecases.md](../payment/usecases.md) |

**알아 두면 좋은 말**

- **회차(`Unit`):** 소설 한 화. 빌리고 환불하는 단위다.
- **대여 이용권:** 결제하면 회차마다 하나씩 생기는 읽을 권한. 원본은 주문이 관리하고 `content-service`가 사본을 갖는다. 기간이 끝나면 읽을 수 없다.
- **예치금:** 미리 충전한 캐시와 보너스 포인트.

`order-service` 하나에 주문과 결제가 함께 있다. 그림의 "주문"과 "결제"는 같은 서비스 안의 두 패키지다. `content-service`와 주고받는 이벤트와 API는 소설 담당과 맞추기 전의 제안이다.

## 주문 1. 장바구니 관리

독자가 빌릴 회차를 모아 둔다.

```mermaid
sequenceDiagram
    actor R as 독자
    participant O as 주문
    R->>O: 회차 담기
    alt 처음 담는 회차
        O-->>R: 담은 항목
    else 이미 담은 회차
        O-->>R: 거절
    end
    R->>O: 장바구니 조회
    O-->>R: 담은 회차 목록
    R->>O: 회차 빼기
    O-->>R: 완료 (담겨 있지 않아도 성공)
```

결제가 확정되면 산 회차만 장바구니에서 사라지고, 결제에 실패하면 그대로 남는다.

- 규칙: [장바구니](spec.md#6-장바구니와-조회-규칙)
- API: [api.md](api.md)
- 대여 중이거나 무료이거나 없는 회차도 담긴다. 주문할 때 거절한다 (Q16, Q37)

## 주문 2. 주문 생성

장바구니의 회차나 바로 고른 회차로 주문을 만든다. 돈은 아직 나가지 않는다.

```mermaid
sequenceDiagram
    actor R as 독자
    participant O as 주문
    participant C as content-service
    participant P as 결제
    R->>O: 회차 주문 (금액은 보내지 않는다)
    O->>C: 판매 여부, 가격, 창작자 조회
    C-->>O: 현재 값
    alt 답이 없거나 약속과 다른 답이 옴
        O-->>R: 잠시 뒤 다시 시도 안내
    else 없거나 팔지 않는 회차가 있음
        O-->>R: 거절
    else 회차와 가격이 같은 결제 대기 주문이 있음
        O-->>R: 기존 주문
    else 회차가 겹치는 다른 주문이 결제 확인 중
        O-->>R: 거절
    else 이미 대여 중이거나 환불 처리 중인 회차가 있음
        O-->>R: 거절
    else 주문할 수 있음
        Note over O: 겹치는 결제 대기 주문은 실패로 바꾼다
        Note over O: 주문 PENDING, 그 시점의 가격과 대여 시간을 복사
        O->>P: 결제 준비
        Note over P: 결제 READY
        O-->>R: 새 주문
    end
```

가격은 회차마다 다를 수 있고 대여 시간은 모든 회차가 같다. 주문한 뒤 회차 가격이 바뀌어도 주문 금액은 그대로다. 그림은 결과를 나눠 보여 주며, 실제 저장과 확인의 순서는 규칙을 따른다.

- 규칙: [주문 생성 절차](spec.md#5-주문-생성-절차), [불변 조건](spec.md#4-불변-조건)
- 다음 단계: [예치금으로 결제](../payment/usecases.md#결제-2-예치금으로-회차-결제), [카드로 결제](../payment/usecases.md#결제-3-카드로-회차-결제)
- 현재 가격은 `content-service`가 회차 정보와 함께 갖는다. 조회 API는 [이슈 117](https://github.com/prgrms-be-adv-devcourse/beadv9_9_subart.com_BE/issues/117)에서 만든다 (Q29)
- 미정: 대여 시간을 몇 시간으로 할지 (Q10). `content-service`가 정해서 회차 정보와 함께 준다

## 주문 3. 주문 내역 조회

무엇을 언제 얼마에 빌렸는지 본다.

```mermaid
sequenceDiagram
    actor R as 독자
    participant O as 주문
    R->>O: 주문 내역 조회
    O-->>R: 주문과 항목별 상태, 대여가 끝나는 시각 (최신순)
```

- 규칙: [주문 내역](spec.md#6-장바구니와-조회-규칙)
- 미정: 지금 읽을 수 있는 회차의 목록을 어디서 보여 줄지 (Q17)

## 주문 4. 회차 열람

빌린 회차를 열어 읽는다. 이용권은 주문이 만들어 이벤트로 알리고, `content-service`가 그 사본으로 열람을 확인한다.

```mermaid
sequenceDiagram
    actor R as 독자
    participant O as order-service
    participant C as content-service
    Note over O: 결제가 확정되면 이용권 생성
    O--)C: 이용권 생성 이벤트 (회차, 끝나는 시각)
    Note over C: 열람 자격 저장. 같은 이벤트가 다시 와도 하나만
    R->>C: 회차 열기
    opt 열람 자격이 아직 없음
        C->>O: 이용권 조회
        O-->>C: 이용권 또는 없음
    end
    alt 무료인 1화
        C-->>R: 본문 (이용권을 보지 않는다)
    else 읽을 수 있는 이용권이 있음
        opt 처음 여는 회차
            Note over C: 첫 열람 시각 기록
        end
        C-->>R: 본문
    else 이용권이 없거나, 기간이 끝났거나, 멈췄거나, 회수됨
        C-->>R: 거절
    end
```

처음 여는 순간이 기록되고, 그 뒤에는 환불할 수 없다. 이벤트가 도착하기 전이면 `content-service`가 주문에 한 번 묻는다.

- 규칙: [content-service와의 계약](spec.md#8-content-service와의-계약)
- 환불할 때 열람을 멈추는 흐름: [회차 환불](../payment/usecases.md#결제-5-회차-환불)
- **미정:** 이벤트의 모양(Q32), 이벤트도 오지 않고 주문도 답하지 않을 때 무엇을 보여 줄지(Q33)

## 상태가 어떻게 바뀌나

```mermaid
stateDiagram-v2
    state "주문" as ord {
        [*] --> PENDING: 주문 생성
        PENDING --> PAID: 결제 확정
        PENDING --> FAILED: 거절, 만료, 새 주문으로 교체
    }
    state "주문 항목" as item {
        state "PENDING" as ip
        state "PAID" as ipaid
        state "CANCELED" as ic
        state "REFUNDED" as ir
        [*] --> ip: 주문 생성
        ip --> ipaid: 결제 확정
        ip --> ic: 결제되지 않고 끝남
        ipaid --> ir: 환불 완료
    }
```

항목을 환불해도 주문은 `PAID`로 남는다. 자세한 조건은 [상태 전이](spec.md#3-상태-전이)에 있다.

미정 항목(Q번호)은 모두 [open-questions.md](../open-questions.md)에 있다.
