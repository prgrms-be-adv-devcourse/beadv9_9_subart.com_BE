-- 로컬 개발용 결제 완료 주문 예시. 결제 승인 API(#233)가 생기기 전까지 이벤트 발송과 열람을 시험할 때 쓴다.
-- 자동으로 실행되지 않는다. order-service를 한 번 띄워 테이블을 만든 뒤 저장소 루트에서 직접 넣는다.
--   docker compose exec -T postgres psql -U subart -d subart_order -v ON_ERROR_STOP=1 < docker/postgres/sample/order-paid.sql
--
-- 회원 43이 회차 9002(novel-units.sql)를 700원에 산 상태다. 주문 5001, 주문 항목 5101, 결제 6001, 이용권 8001.
-- 다시 실행하면 이 번호의 행만 지우고 새로 넣어, 두 이벤트가 보내지 않은 상태로 돌아간다.
-- 결제 시각은 처음 실행한 때 그대로 둔다. 같은 이벤트 번호로 시각이 바뀌면 정산이 받지 않고 order.payment.dlt로 보낸다.
-- PaymentResultListener를 거치지 않고 결과만 넣는다. payment 테이블에는 넣지 않는다.

DO $$
DECLARE
    approved timestamptz := COALESCE(
        (SELECT occurred_at FROM outbox_event WHERE event_id = '00000000-0000-7000-8000-000000006001'),
        date_trunc('second', now()));
    ends     timestamptz := approved + interval '72 hours';
    iso      text := 'YYYY-MM-DD"T"HH24:MI:SS"Z"';
BEGIN
    DELETE FROM outbox_event WHERE event_id IN ('00000000-0000-7000-8000-000000006001', '00000000-0000-7000-8000-000000008001');
    DELETE FROM rental_entitlement WHERE id = 8001;
    DELETE FROM order_item WHERE id = 5101;
    DELETE FROM orders WHERE id = 5001;

    INSERT INTO orders (id, member_id, order_no, total_amount, status, created_at)
    VALUES (5001, 43, '20261231-MCKPAY01', 700, 'PAID', approved - interval '1 minute');
    INSERT INTO order_item (id, order_id, member_id, unit_id, creator_id, price, duration_seconds, status, ends_at)
    VALUES (5101, 5001, 43, 9002, 7, 700, 259200, 'PAID', ends);
    INSERT INTO rental_entitlement (id, order_item_id, member_id, unit_id, starts_at, ends_at, event_sequence)
    VALUES (8001, 5101, 43, 9002, approved, ends, 1);

    INSERT INTO outbox_event (event_id, event_type, aggregate_type, aggregate_id, aggregate_seq, message_key, payload, occurred_at, attempt_count, created_at)
    VALUES ('00000000-0000-7000-8000-000000006001', 'PAYMENT_CONFIRMED', 'PAYMENT', 6001, 1, 6001,
            jsonb_build_object('paymentId', 6001, 'approvedAt', to_char(approved AT TIME ZONE 'UTC', iso),
                               'items', jsonb_build_array(jsonb_build_object('orderItemId', 5101, 'creatorId', 7, 'price', 700.00))),
            approved, 0, approved),
           ('00000000-0000-7000-8000-000000008001', 'ENTITLEMENT_GRANTED', 'RENTAL_ENTITLEMENT', 8001, 1, 8001,
            jsonb_build_object('rentalEntitlementId', 8001, 'memberId', 43, 'unitId', 9002,
                               'startsAt', to_char(approved AT TIME ZONE 'UTC', iso), 'endsAt', to_char(ends AT TIME ZONE 'UTC', iso)),
            approved, 0, approved);
END $$;
