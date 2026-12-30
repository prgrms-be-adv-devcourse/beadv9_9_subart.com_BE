-- 음악 테이블이 창작자를 가리키는 컬럼을 uuid에서 bigint로 바꾼다 (content-service, DB subart_content)
--
-- 모든 서비스의 식별자를 Long으로 바꾸는 일의 하나다. 창작자의 id는 user-service가 매긴다.
-- 릴리스와 권리 확인의 창작자는 그 테이블의 id를 바꾸는 파일에서 함께 바꾼다.
--
-- 주의: 등록해 둔 음악 데이터를 모두 지운다(2026-12-29 결정). 처음 넣은 장르는 그대로 남는다.
-- 가격 버전은 트리거가 DELETE를 막지만 TRUNCATE는 막지 않는다.

TRUNCATE music_artist, music_artist_genre, music_release, music_release_track,
    music_track, music_track_credit, music_track_price_version,
    music_audio_version, music_audio_rendition, music_rights_declaration,
    music_playback_eligibility, music_playback_grant;

-- 행을 비웠으므로 USING의 값은 쓰이지 않는다. uuid를 숫자로 바꾸는 방법이 없어 NULL을 적는다.
ALTER TABLE music_artist ALTER COLUMN owner_creator_id TYPE bigint USING NULL;
ALTER TABLE music_track ALTER COLUMN owner_creator_id TYPE bigint USING NULL;
ALTER TABLE music_track_price_version ALTER COLUMN created_by_creator_id TYPE bigint USING NULL;
