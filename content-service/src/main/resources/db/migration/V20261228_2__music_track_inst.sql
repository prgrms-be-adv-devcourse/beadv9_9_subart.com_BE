-- 트랙에 연주곡 표시를 더한다 (content-service, DB subart_content)
--
-- 연주곡이면 가사와 가사 언어가 없다(2026-12-28 결정). 같은 규칙을 MusicTrack.updateInfo도 검사한다.
-- 이미 있는 트랙은 모두 연주곡이 아닌 것으로 둔다.

ALTER TABLE music_track
    ADD COLUMN is_inst boolean NOT NULL DEFAULT false;

ALTER TABLE music_track
    ADD CONSTRAINT ck_music_track_inst_has_no_lyrics CHECK (NOT is_inst OR (lyrics IS NULL AND language IS NULL));
