-- 모든 회차의 대여 가격을 100원부터 1,000원까지로 한다 (content-service, DB subart_content)
--
-- 전에는 무료 회차에 0원을 넣었다(V20261230_11). 이제 무료 회차에도 유료가 되면 받을 가격을 적는다(ND-19, 2026-12-30 결정).
-- 무료 범위를 줄여도 가격 없이 유료가 되는 회차가 생기지 않는다. 무료인지는 시즌의 무료 범위만 정한다.
-- 0원인 행이 있으면 CHECK를 좁힐 수 없어서 가장 낮은 값인 100원으로 바꾼다. 회차를 등록하는 기능이 아직 없어서 손으로 넣은 예시 데이터뿐이다.

UPDATE novel_unit SET rental_price_amount = 100 WHERE rental_price_amount = 0;

ALTER TABLE novel_unit DROP CONSTRAINT ck_novel_unit_rental_price_range;
ALTER TABLE novel_unit ADD CONSTRAINT ck_novel_unit_rental_price_range
    CHECK (rental_price_amount BETWEEN 100 AND 1000);
