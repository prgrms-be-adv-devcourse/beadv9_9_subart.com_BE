-- 대여 이용권은 content-service가 관리한다. 이 테이블에 남아 있던 행도 함께 지워진다
DROP TABLE rental_entitlement;

-- 대여가 끝나는 시각. 결제가 확정될 때 채우고, 결제된 적 없는 항목은 비어 있다
ALTER TABLE order_item
    ADD COLUMN ends_at timestamptz,
    ADD CONSTRAINT ck_order_item_ends_at
        CHECK ((status IN ('PAID', 'REFUNDED')) = (ends_at IS NOT NULL));

-- 대여 중인지 확인할 때 쓴다. 환불이 끝나기 전까지 항목은 PAID라 환불 처리 중인 회차도 여기서 찾는다
CREATE INDEX ix_order_item_member_unit_ends_at_paid ON order_item
    (member_id, unit_id, ends_at) WHERE status = 'PAID';
