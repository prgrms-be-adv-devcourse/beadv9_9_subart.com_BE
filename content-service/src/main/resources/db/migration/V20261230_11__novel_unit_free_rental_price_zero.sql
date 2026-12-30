-- 무료 회차의 대여 가격을 0원으로 넣을 수 있게 한다 (content-service, DB subart_content)
--
-- 가격을 비울 수 없게 되면서(V20261230_10) 무료 회차에 넣을 값이 필요하다(2026-12-30 결정). 유료 회차는 그대로 100원부터 1,000원까지다.
-- 무료인지는 시즌의 무료 범위가 정하므로, 유료 회차에 0원을 넣는 것은 여기서 막지 못한다. 0원인 회차는 팔지 않는다(NovelUnit.isRentable).

ALTER TABLE novel_unit DROP CONSTRAINT ck_novel_unit_rental_price_range;
ALTER TABLE novel_unit ADD CONSTRAINT ck_novel_unit_rental_price_range
    CHECK (rental_price_amount = 0 OR rental_price_amount BETWEEN 100 AND 1000);
