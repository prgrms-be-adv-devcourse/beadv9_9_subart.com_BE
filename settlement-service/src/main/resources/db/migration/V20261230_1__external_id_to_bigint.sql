-- 다른 서비스가 주는 식별자를 uuid에서 bigint로 바꾼다 (settlement-service, DB subart_settlement)
--
-- 팀이 모든 서비스의 식별자를 Long으로 정했다(2026-12-29 결정). 정산은 두 번에 나눠 바꾼다.
--   이 파일: 다른 서비스가 매기는 id(창작자, 주문 항목, 결제)를 담는 컬럼
--   다음 파일: 정산 테이블 자신의 id와 서로 가리키는 컬럼
-- 환불 식별자는 컬럼이 없다. payout_hold.source_key와 adjustment.source_event_key에 'REFUND:{id}' 글자로 들어간다.
--
-- 주의: 정산 데이터를 모두 지운다. uuid는 숫자로 바꿀 수 없고, 아직 개발 중이라 살릴 데이터가 없다.

TRUNCATE allocation, monthly_settlement, monthly_settlement_item, payout_request, payout_entry, adjustment, payout_hold;

-- 행을 비웠으므로 USING의 값은 쓰이지 않는다. uuid를 숫자로 바꾸는 방법이 없어 NULL을 적는다.
ALTER TABLE allocation ALTER COLUMN order_item_id TYPE bigint USING NULL;
ALTER TABLE allocation ALTER COLUMN creator_id TYPE bigint USING NULL;
ALTER TABLE monthly_settlement ALTER COLUMN creator_id TYPE bigint USING NULL;
ALTER TABLE payout_hold ALTER COLUMN payment_id TYPE bigint USING NULL;
ALTER TABLE payout_hold ALTER COLUMN creator_id TYPE bigint USING NULL;
