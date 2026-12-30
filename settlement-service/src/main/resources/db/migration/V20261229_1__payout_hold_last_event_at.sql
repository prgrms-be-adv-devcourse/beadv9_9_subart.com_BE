-- 보류에 마지막으로 반영한 이벤트의 발생 시각을 남긴다.
-- 환불이 거절된 뒤 다시 요청하면 환불 식별자가 같아서, 늦게 도착한 앞선 거절이 새 요청의 보류를 풀 수 있다.
-- 이 값보다 늦지 않은 이벤트는 이미 지난 일이라 반영하지 않는다
ALTER TABLE payout_hold
    ADD COLUMN last_event_at timestamptz;

UPDATE payout_hold
SET last_event_at = COALESCE(released_at, created_at);

ALTER TABLE payout_hold
    ALTER COLUMN last_event_at SET NOT NULL;
