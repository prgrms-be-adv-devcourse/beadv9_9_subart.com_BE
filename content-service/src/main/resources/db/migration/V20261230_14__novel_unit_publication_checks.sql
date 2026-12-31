-- 회차의 예약 시각 컬럼과 회차 버전의 CHECK를 도메인의 규칙에 맞게 고친다 (content-service, DB subart_content)
--
--   1. 예약한 공개 시각의 이름을 publish_at에서 scheduled_at으로 바꾼다. 실제로 공개된 시각인 published_at과 헷갈리지 않게 한다.
--      이 값은 공개하거나 예약을 취소해도 지우지 않는다. 마지막으로 예약한 시각이 기록으로 남는다.
--      그래서 CHECK는 전과 같이 "예약 중이면 시각이 있다"만 본다. 예약 중인지는 status로 판단한다.
--      컬럼의 이름을 바꾸면 CHECK와 인덱스의 식은 PostgreSQL이 따라 바꾼다. 여기서는 둘의 이름만 맞춘다.
--   2. 원고의 글자 수는 1 이상이다. 전에는 0도 받았다. 글자가 없는 원고는 EPUB 검사가 거절한다.
-- 글자 수가 0인 버전이 있으면 여기서 실패한다. 원고를 임의로 고치거나 지우지 않는다. 원고를 올리는 기능은 아직 없다.

ALTER TABLE novel_unit RENAME COLUMN publish_at TO scheduled_at;
ALTER TABLE novel_unit RENAME CONSTRAINT ck_novel_unit_publish_at TO ck_novel_unit_scheduled_at;
ALTER INDEX ix_novel_unit_publish_at RENAME TO ix_novel_unit_scheduled_at;

ALTER TABLE novel_unit_version DROP CONSTRAINT ck_novel_unit_version_character_count;
ALTER TABLE novel_unit_version ADD CONSTRAINT ck_novel_unit_version_character_count
    CHECK (character_count > 0);
