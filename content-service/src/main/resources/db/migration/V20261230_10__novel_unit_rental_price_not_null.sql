-- 모든 회차가 대여 가격을 갖게 한다 (content-service, DB subart_content)
--
-- 전에는 가격을 정하지 않은 회차를 비워 둘 수 있었다. 이제 작성 중인 회차와 무료 회차도 비울 수 없다(2026-12-30 결정).
-- 무료 범위를 줄여 무료 회차가 유료가 되어도 가격 없는 회차가 생기지 않는다.
-- 회차를 등록하는 기능은 아직 없다. 손으로 넣은 가격 없는 회차가 있으면 여기서 실패한다. 가격을 임의로 채우지 않는다.

ALTER TABLE novel_unit ALTER COLUMN rental_price_amount SET NOT NULL;
