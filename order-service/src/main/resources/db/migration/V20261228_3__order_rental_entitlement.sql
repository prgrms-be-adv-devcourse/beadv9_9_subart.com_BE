-- 대여 이용권의 원본 (RentalEntitlement). 결제가 확정된 주문 항목마다 하나다. content-service는 이벤트로 받은 사본을 쓴다
-- 상태 컬럼 없이 ends_at과 revoked_at으로 판단한다. first_read_at은 content-service가 알려 준 값이라 늦을 수 있다
CREATE TABLE rental_entitlement (
    id uuid NOT NULL,
    order_item_id uuid NOT NULL,
    member_id uuid NOT NULL,
    unit_id uuid NOT NULL,
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    first_read_at timestamptz,
    revoked_at timestamptz,
    event_sequence bigint NOT NULL,
    CONSTRAINT pk_rental_entitlement PRIMARY KEY (id),
    CONSTRAINT uq_rental_entitlement_order_item
        UNIQUE (order_item_id),
    CONSTRAINT fk_rental_entitlement_order_item
        FOREIGN KEY (order_item_id) REFERENCES order_item (id),
    CONSTRAINT ck_rental_entitlement_period
        CHECK (ends_at > starts_at),
    CONSTRAINT ck_rental_entitlement_event_sequence
        CHECK (event_sequence >= 1)
);

-- 회원이 이 회차를 지금 읽을 수 있는지 찾을 때 쓴다
CREATE INDEX ix_rental_entitlement_member_unit_ends_at ON rental_entitlement
    (member_id, unit_id, ends_at);
