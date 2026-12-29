-- 회원의 주문 내역을 최신순으로 한 쪽씩 읽을 때 쓴다
CREATE INDEX ix_orders_member_created_at ON orders
    (member_id, created_at, id);
