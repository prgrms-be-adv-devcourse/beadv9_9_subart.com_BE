-- 트랙 가격의 규칙을 DB에서도 지킨다 (content-service, DB subart_content)
--
-- 주문과 정산이 가격 버전의 식별자와 금액을 가져간다. 틀린 값이 한 번 나가면 고치기 어렵다.
-- 애플리케이션을 거치지 않는 SQL에서도 지켜지도록 넷을 더한다(2026-12-27 결정).
--   1. 트랙의 현재 가격은 그 트랙의 가격 버전이다.
--   2. 가격은 1,000,000원을 넘지 않는다. 100원 이상은 기준 테이블에 이미 있다.
--   3. 가격은 1원 단위다.
--   4. 가격 버전은 고치거나 지울 수 없다. 새 버전을 더한다.
-- 금액의 기준은 Money.trackPrice다. 상한을 바꾸면 여기의 CHECK도 새 파일로 함께 바꾼다.
--
-- TRUNCATE와 트리거를 끄는 것은 막지 않는다. 실수를 막는 장치이지 권한을 통제하는 장치가 아니다.

-- 1. 전에는 가격 버전의 id만 봐서 다른 트랙의 가격도 가리킬 수 있었다. 트랙까지 함께 본다.
--    외래 키가 가리키는 쪽에는 유일 조건이 있어야 하므로 (track_id, id)를 먼저 만든다.
ALTER TABLE music_track_price_version
    ADD CONSTRAINT uq_music_track_price_version_track_id_id UNIQUE (track_id, id);

ALTER TABLE music_track
    DROP CONSTRAINT fk_music_track_current_price_version_id;

ALTER TABLE music_track
    ADD CONSTRAINT fk_music_track_current_price_version_id FOREIGN KEY (id, current_price_version_id)
        REFERENCES music_track_price_version (track_id, id) DEFERRABLE INITIALLY IMMEDIATE;

-- 2, 3.
ALTER TABLE music_track_price_version
    ADD CONSTRAINT ck_music_track_price_version_max_price CHECK (price_amount <= 1000000);

ALTER TABLE music_track_price_version
    ADD CONSTRAINT ck_music_track_price_version_whole_won CHECK (price_amount = trunc(price_amount));

-- 4.
CREATE FUNCTION reject_music_track_price_version_change() RETURNS trigger
    LANGUAGE plpgsql AS
$$
BEGIN
    RAISE EXCEPTION '가격 버전은 고치거나 지울 수 없다. 새 버전을 더한다. id=%', OLD.id
        USING ERRCODE = 'integrity_constraint_violation';
END;
$$;

CREATE TRIGGER tr_music_track_price_version_immutable
    BEFORE UPDATE OR DELETE ON music_track_price_version
    FOR EACH ROW EXECUTE FUNCTION reject_music_track_price_version_change();
