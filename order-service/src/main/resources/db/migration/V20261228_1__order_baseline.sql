-- 장바구니 항목 (CartItem)
CREATE TABLE cart_item (
    id uuid NOT NULL,
    member_id uuid NOT NULL,
    unit_id uuid NOT NULL,
    created_at timestamptz NOT NULL,
    CONSTRAINT pk_cart_item PRIMARY KEY (id),
    CONSTRAINT uq_cart_item_member_unit
        UNIQUE (member_id, unit_id)
);


-- 주문 (Order). order는 SQL 예약어라 이 테이블만 복수형이다
CREATE TABLE orders (
    id uuid NOT NULL,
    member_id uuid NOT NULL,
    order_no varchar(255) NOT NULL,
    total_amount numeric(19,2) NOT NULL,
    status varchar(255) NOT NULL,
    created_at timestamptz NOT NULL,
    CONSTRAINT pk_orders PRIMARY KEY (id),
    CONSTRAINT uq_orders_order_no
        UNIQUE (order_no),
    CONSTRAINT ck_orders_status
        CHECK (status IN ('PENDING', 'PAID', 'FAILED')),
    CONSTRAINT ck_orders_total_amount
        CHECK (total_amount > 0)
);


-- 주문 항목 (OrderItem). creator_id, price, duration_seconds는 주문 시점 값이다
CREATE TABLE order_item (
    id uuid NOT NULL,
    order_id uuid NOT NULL,
    member_id uuid NOT NULL,
    unit_id uuid NOT NULL,
    creator_id uuid NOT NULL,
    price numeric(19,2) NOT NULL,
    duration_seconds bigint NOT NULL,
    status varchar(255) NOT NULL,
    CONSTRAINT pk_order_item PRIMARY KEY (id),
    CONSTRAINT fk_order_item_orders
        FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT ck_order_item_status
        CHECK (status IN ('PENDING', 'PAID', 'CANCELED', 'REFUNDED')),
    CONSTRAINT ck_order_item_price
        CHECK (price > 0),
    CONSTRAINT ck_order_item_duration_seconds
        CHECK (duration_seconds > 0)
);

-- 회원과 회차마다 결제 대기 항목은 하나다. 끝난 항목(PAID, CANCELED, REFUNDED)은 여러 개 남을 수 있다
CREATE UNIQUE INDEX uq_order_item_member_unit_pending ON order_item
    (member_id, unit_id) WHERE status = 'PENDING';


-- 대여 이용권 (RentalEntitlement). 상태 컬럼 없이 ends_at과 revoked_at으로 판단한다
CREATE TABLE rental_entitlement (
    id uuid NOT NULL,
    order_item_id uuid NOT NULL,
    member_id uuid NOT NULL,
    unit_id uuid NOT NULL,
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    first_read_at timestamptz,
    revoked_at timestamptz,
    CONSTRAINT pk_rental_entitlement PRIMARY KEY (id),
    CONSTRAINT uq_rental_entitlement_order_item
        UNIQUE (order_item_id),
    CONSTRAINT fk_rental_entitlement_order_item
        FOREIGN KEY (order_item_id) REFERENCES order_item (id),
    CONSTRAINT ck_rental_entitlement_period
        CHECK (ends_at > starts_at)
);

CREATE INDEX ix_rental_entitlement_member_unit_ends_at ON rental_entitlement
    (member_id, unit_id, ends_at);
