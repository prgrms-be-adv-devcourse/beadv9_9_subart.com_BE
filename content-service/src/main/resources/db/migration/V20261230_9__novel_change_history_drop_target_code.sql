-- 소설 변경 이력이 모든 대상을 id로 가리키게 한다 (content-service, DB subart_content)
--
-- target_code는 장르와 태그에 id가 없을 때 코드를 적으려고 둔 컬럼이다.
-- V20261229_3에서 장르와 태그에도 id가 생겨 target_id 하나로 가리킬 수 있다(2026-12-30 결정).
-- 이력을 남기는 기능은 아직 없어서 지워지는 값이 없다.

-- target_id와 target_code 가운데 하나만 채우게 하던 CHECK다. 컬럼이 하나만 남으므로 NOT NULL이 대신한다.
ALTER TABLE novel_change_history DROP CONSTRAINT ck_novel_change_history_target;
ALTER TABLE novel_change_history DROP COLUMN target_code;
ALTER TABLE novel_change_history ALTER COLUMN target_id SET NOT NULL;
