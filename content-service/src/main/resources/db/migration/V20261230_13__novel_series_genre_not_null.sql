-- 시리즈의 대표 장르를 비울 수 없게 한다 (content-service, DB subart_content)
--
-- 장르가 없는 작품은 장르별 목록에 나오지 않는다. 작품을 등록할 때 반드시 하나를 고르게 한다(ND-20, 2026-12-30 결정).
-- 비어 있는 행은 '기타'(etc)로 채운다. 작품을 등록하는 기능이 아직 없어서 손으로 넣은 예시 데이터뿐이다.

UPDATE novel_series SET genre_id = (SELECT id FROM novel_genre WHERE code = 'etc') WHERE genre_id IS NULL;

ALTER TABLE novel_series ALTER COLUMN genre_id SET NOT NULL;
