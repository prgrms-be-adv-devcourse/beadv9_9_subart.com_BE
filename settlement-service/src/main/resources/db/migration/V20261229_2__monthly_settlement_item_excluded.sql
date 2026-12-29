-- 정산 항목을 지급에서 제외했는지 남긴다.
-- 환불 요청이 들어온 배분을 정산서에서 빼지 않고 항목은 그대로 둔 채 지급에서만 제외한다.
-- 창작자가 정산서를 보면 어느 배분이 왜 지급되지 않았는지 알 수 있다.
-- 정산서의 total_amount는 제외하지 않은 항목의 합이다
ALTER TABLE monthly_settlement_item
    ADD COLUMN excluded boolean NOT NULL DEFAULT false;
