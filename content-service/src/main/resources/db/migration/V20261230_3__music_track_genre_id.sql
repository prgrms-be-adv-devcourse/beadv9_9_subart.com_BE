-- 음악 트랙이 장르를 코드 대신 id로 가리키게 하고, 장르를 하나 꼭 고르게 한다 (content-service, DB subart_content)
--
-- 모든 서비스의 식별자를 Long으로 바꾸는 일의 하나다. 장르의 id는 앞 파일(V20261230_2)에서 만들었다.
-- 전에는 트랙의 장르를 비워 둘 수 있었다. 맞는 장르가 없으면 기타(etc)를 고른다(2026-12-30 결정).
--
-- 주의: 등록해 둔 트랙과 트랙에 딸린 데이터를 모두 지운다(2026-12-29 결정). 아티스트와 장르는 그대로 남는다.
-- 가격 버전은 트리거가 DELETE를 막지만 TRUNCATE는 막지 않는다.

TRUNCATE music_track, music_track_credit, music_track_price_version, music_release_track,
    music_audio_version, music_audio_rendition, music_rights_declaration,
    music_playback_eligibility, music_playback_grant;

-- 코드 컬럼을 지우면 그 컬럼에 걸린 외래 키(fk_music_track_genre_code)도 함께 지워진다.
ALTER TABLE music_track DROP COLUMN genre_code;
ALTER TABLE music_track ADD COLUMN genre_id bigint NOT NULL;
ALTER TABLE music_track ADD CONSTRAINT fk_music_track_genre_id FOREIGN KEY (genre_id) REFERENCES music_genre (id) DEFERRABLE INITIALLY IMMEDIATE;
