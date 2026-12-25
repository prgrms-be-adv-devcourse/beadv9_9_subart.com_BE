-- 음원 버전의 반려 사유에 미리듣기 구간 항목 추가 (content-service, DB subart_content)
--
-- 미리듣기 구간은 파일을 올리기 전에 받는다. 곡 길이는 올라온 파일을 분석해야 알 수 있다.
-- 분석한 길이로 보았을 때 구간이 곡 밖이거나 곡 길이의 절반을 넘으면 그 음원 버전을 반려한다.
-- 그 사유 PREVIEW_OUT_OF_RANGE를 허용값에 더한다(2026-12-26 결정).
--
-- CHECK의 허용값은 고칠 수 없어서 지우고 같은 이름으로 다시 만든다.
-- 값의 기준은 Java enum MusicAudioRejectionReason이다. 둘을 같이 바꾼다.
-- 이미 있는 행의 값은 모두 이전 허용값 안에 있으므로 새 CHECK를 그대로 통과한다.

ALTER TABLE music_audio_version
    DROP CONSTRAINT ck_music_audio_version_rejection_reason;

ALTER TABLE music_audio_version
    ADD CONSTRAINT ck_music_audio_version_rejection_reason CHECK (rejection_reason IN ('UNSUPPORTED_FORMAT', 'CORRUPTED_FILE', 'DURATION_OUT_OF_RANGE', 'FILE_TOO_LARGE', 'UNSUPPORTED_AUDIO_SPEC', 'PREVIEW_OUT_OF_RANGE', 'UPLOAD_EXPIRED'));
