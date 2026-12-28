-- 지급 보류 (PayoutHold)
create table payout_hold (
    id uuid NOT NULL,
    payment_id uuid NOT NULL,
    creator_id uuid,
    source_key varchar(255) NOT NULL,
    reason_code varchar(255) NOT NULL,
    is_active boolean NOT NULL,
    created_at timestamptz NOT NULL,
    released_at timestamptz,
    CONSTRAINT pk_payout_hold PRIMARY KEY (id),
    CONSTRAINT uq_payout_hold_payment_source
        UNIQUE (payment_id, source_key)
);

CREATE INDEX ix_payout_hold_creator_active ON payout_hold
    (creator_id, is_active);


-- 배분 (Allocation)
create table allocation (
    id uuid NOT NULL,
    order_item_id uuid NOT NULL,
    creator_id uuid NOT NULL,
    revenue_source_type varchar(255) NOT NULL,
    basis_amount numeric(19,2) NOT NULL,
    creator_rate_bps int NOT NULL,
    creator_amount numeric(19,2) NOT NULL,
    platform_amount numeric(19,2) NOT NULL,
    status varchar(255) NOT NULL,
    recognized_at timestamptz NOT NULL,
    calculated_at timestamptz NOT NULL,
    version bigint NOT NULL,
    CONSTRAINT pk_allocation PRIMARY KEY (id),
    CONSTRAINT uq_allocation_order_item_id_creator_id
        UNIQUE (order_item_id, creator_id),
    CONSTRAINT ck_allocation_revenue_source_type
        CHECK (revenue_source_type IN ('RENTAL_SALE')),
    CONSTRAINT ck_allocation_status
        CHECK (status IN ('CALCULATED', 'HELD', 'BATCHED', 'SETTLED', 'VOID')),
    CONSTRAINT ck_allocation_basis_amount
        CHECK (basis_amount > 0),
    CONSTRAINT ck_allocation_amount_sum
        CHECK (creator_amount + platform_amount = basis_amount)
);

CREATE INDEX ix_allocation_status_recognized_at ON allocation
    (status, recognized_at);


-- 월 정산서 (MonthlySettlement)
-- monthly_settlement_item가 이 테이블을 FK로 가리키므로 먼저 만든다
create table monthly_settlement (
    id uuid NOT NULL,
    creator_id uuid NOT NULL,
    period_start_date date NOT NULL,
    period_end_date_exclusive date NOT NULL,
    scheduled_payout_date date NOT NULL,
    total_amount numeric(19,2) NOT NULL,
    status varchar(255) NOT NULL,
    version bigint NOT NULL,
    CONSTRAINT pk_monthly_settlement PRIMARY KEY (id),
    CONSTRAINT uq_monthly_settlement_creator_period_start
        UNIQUE (creator_id, period_start_date),
    CONSTRAINT ck_monthly_settlement_status
        CHECK (status IN ('DRAFT', 'READY', 'PROCESSING', 'PAID', 'HELD')),
    CONSTRAINT ck_monthly_settlement_total_amount
        CHECK (total_amount >= 0)
);


-- 정산 항목 (MonthlySettlementItem)
create table monthly_settlement_item (
    id uuid NOT NULL,
    monthly_settlement_id uuid NOT NULL,
    allocation_id uuid NOT NULL,
    creator_amount numeric(19,2) NOT NULL,
    CONSTRAINT pk_monthly_settlement_item PRIMARY KEY (id),
    CONSTRAINT uq_monthly_settlement_item_allocation
        UNIQUE (allocation_id),
    CONSTRAINT fk_monthly_settlement_item_monthly_settlement
        FOREIGN KEY (monthly_settlement_id) REFERENCES monthly_settlement (id)
);


-- 지급 요청 (PayoutRequest)
create table payout_request (
    id uuid NOT NULL,
    monthly_settlement_id uuid NOT NULL,
    adjustment_id uuid,
    obligation_key varchar(255) NOT NULL,
    provider_request_key varchar(255) NOT NULL,
    provider_transfer_id varchar(255),
    requested_amount numeric(19,2) NOT NULL,
    status varchar(255) NOT NULL,
    requested_at timestamptz NOT NULL,
    version bigint NOT NULL,
    CONSTRAINT pk_payout_request PRIMARY KEY (id),
    CONSTRAINT uq_payout_request_adjustment
        UNIQUE (adjustment_id),
    CONSTRAINT uq_payout_request_obligation_key
        UNIQUE (obligation_key),
    CONSTRAINT uq_payout_request_provider_request_key
        UNIQUE (provider_request_key),
    CONSTRAINT uq_payout_request_provider_transfer_id
        UNIQUE (provider_transfer_id),
    CONSTRAINT ck_payout_request_status
        CHECK (status IN ('REQUESTED', 'PROCESSING', 'UNKNOWN', 'SUCCEEDED', 'FAILED')),
    CONSTRAINT ck_payout_request_requested_amount
        CHECK (requested_amount > 0)
);

CREATE INDEX ix_payout_request_status ON payout_request
    (status);


-- 지급 원장 (PayoutEntry)
create table payout_entry (
    id uuid NOT NULL,
    monthly_settlement_id uuid NOT NULL,
    payout_request_id uuid,
    adjustment_id uuid,
    entry_type varchar(255) NOT NULL,
    signed_amount numeric(19,2) NOT NULL,
    occurred_at timestamptz NOT NULL,
    CONSTRAINT pk_payout_entry PRIMARY KEY (id),
    CONSTRAINT uq_payout_entry_payout_request
        UNIQUE (payout_request_id),
    CONSTRAINT uq_payout_entry_adjustment
        UNIQUE (adjustment_id),
    CONSTRAINT ck_payout_entry_entry_type
        CHECK (entry_type IN ('TRANSFER', 'OFFSET'))
);


-- 조정 (Adjustment)
create table adjustment (
    id uuid NOT NULL,
    allocation_id uuid NOT NULL,
    original_payout_entry_id uuid NOT NULL,
    source_event_key varchar(255) NOT NULL,
    signed_amount numeric(19,2) NOT NULL,
    reason_code varchar(255) NOT NULL,
    status varchar(255) NOT NULL,
    created_at timestamptz NOT NULL,
    CONSTRAINT pk_adjustment PRIMARY KEY (id),
    CONSTRAINT uq_adjustment_allocation_source_event
        UNIQUE (allocation_id, source_event_key),
    CONSTRAINT ck_adjustment_status
        CHECK (status IN ('OPEN', 'OFFSET', 'PAYABLE', 'SETTLED', 'DISPUTED')),
    CONSTRAINT ck_adjustment_signed_amount
        CHECK (signed_amount <> 0)
);


-- 서비스 안의 참조에 거는 FK. 테이블끼리 서로 가리켜서 테이블을 모두 만든 뒤에 건다
ALTER TABLE monthly_settlement_item
    ADD CONSTRAINT fk_monthly_settlement_item_allocation
        FOREIGN KEY (allocation_id) REFERENCES allocation (id);

ALTER TABLE payout_request
    ADD CONSTRAINT fk_payout_request_monthly_settlement
        FOREIGN KEY (monthly_settlement_id) REFERENCES monthly_settlement (id),
    ADD CONSTRAINT fk_payout_request_adjustment
        FOREIGN KEY (adjustment_id) REFERENCES adjustment (id);

ALTER TABLE payout_entry
    ADD CONSTRAINT fk_payout_entry_monthly_settlement
        FOREIGN KEY (monthly_settlement_id) REFERENCES monthly_settlement (id),
    ADD CONSTRAINT fk_payout_entry_payout_request
        FOREIGN KEY (payout_request_id) REFERENCES payout_request (id),
    ADD CONSTRAINT fk_payout_entry_adjustment
        FOREIGN KEY (adjustment_id) REFERENCES adjustment (id);

ALTER TABLE adjustment
    ADD CONSTRAINT fk_adjustment_allocation
        FOREIGN KEY (allocation_id) REFERENCES allocation (id),
    ADD CONSTRAINT fk_adjustment_original_payout_entry
        FOREIGN KEY (original_payout_entry_id) REFERENCES payout_entry (id);
