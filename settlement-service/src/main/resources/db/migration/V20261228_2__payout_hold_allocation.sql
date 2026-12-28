-- 지급 보류가 멈춘 배분을 직접 가리키게 한다.
-- 환불은 주문 항목 단위인데 payout_hold에는 결제(payment_id)만 있어서, 어느 배분을 멈췄는지 찾을 수 없었다.
-- 창작자나 결제 전체를 멈추는 보류는 allocation_id를 비워 둔다
ALTER TABLE payout_hold
    ADD COLUMN allocation_id uuid;

ALTER TABLE payout_hold
    ADD CONSTRAINT fk_payout_hold_allocation
        FOREIGN KEY (allocation_id) REFERENCES allocation (id);

-- 같은 환불로 같은 배분을 두 번 보류하지 않는다.
-- 한 결제에 든 주문 항목 여러 개가 따로 환불될 수 있어서 결제 기준 유니크는 내린다
ALTER TABLE payout_hold
    DROP CONSTRAINT uq_payout_hold_payment_source;

ALTER TABLE payout_hold
    ADD CONSTRAINT uq_payout_hold_allocation_source
        UNIQUE (allocation_id, source_key);
