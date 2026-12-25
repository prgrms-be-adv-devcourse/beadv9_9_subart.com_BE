-- 음악 도메인 기준 테이블 (content-service, DB subart_content)
--
-- 음악 테이블 13개를 만든다. 설계 기준은 ERD v1.17의 content-service DBML이다.
--   music_genre, music_artist, music_artist_genre, music_release, music_release_track,
--   music_track, music_track_credit, music_track_price_version,
--   music_audio_version, music_audio_rendition, music_rights_declaration,
--   music_playback_eligibility, music_playback_grant
--
-- 규칙
--   * 적용된 마이그레이션 파일은 고치지 않는다. 바꿀 것은 새 버전 파일로 더한다.
--   * 테이블과 컬럼의 모양은 엔터티 매핑을 기준으로 한다. 길이를 정하지 않은 문자열은 varchar(255)다.
--   * enum 컬럼은 varchar(255)와 CHECK다. 허용값의 기준은 Java enum이고, CHECK 이름은 ck_<테이블>_<컬럼>이다.
--   * 다른 서비스의 테이블을 가리키는 컬럼(owner_creator_id, user_id, policy_version_id 등)에는 FK를 두지 않는다.
--   * FK는 모두 DEFERRABLE INITIALLY IMMEDIATE다. 기본은 문장마다 검사하고, 필요한 트랜잭션에서만 미룰 수 있다.
--   * music_track은 현재 음원 버전·현재 가격 버전과 서로 가리키므로 FK를 테이블을 모두 만든 뒤에 건다.

-- -----------------------------------------------------------------------------
-- 장르 (기준 정보)
-- -----------------------------------------------------------------------------

CREATE TABLE music_genre (
    code         varchar(40) NOT NULL,
    display_name varchar(60) NOT NULL,
    sort_order   smallint NOT NULL DEFAULT 0,
    is_active    boolean NOT NULL DEFAULT true,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz NOT NULL,
    CONSTRAINT pk_music_genre PRIMARY KEY (code),
    CONSTRAINT uq_music_genre_display_name UNIQUE (display_name),
    CONSTRAINT ck_music_genre_code_format CHECK (code ~ '^[a-z][a-z0-9_]{1,39}$')
);

-- -----------------------------------------------------------------------------
-- 아티스트
-- -----------------------------------------------------------------------------

CREATE TABLE music_artist (
    id                uuid NOT NULL,
    owner_creator_id  uuid NOT NULL,
    name              varchar(100) NOT NULL,
    bio               text,
    profile_image_key varchar(255),
    created_at        timestamptz NOT NULL,
    updated_at        timestamptz NOT NULL,
    CONSTRAINT pk_music_artist PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uq_music_artist_owner_name ON music_artist (owner_creator_id, name);

-- 아티스트의 장르 목록(@ElementCollection). 엔터티 매핑과 같게 PK 없이 UNIQUE로 둔다.
CREATE TABLE music_artist_genre (
    artist_id  uuid NOT NULL,
    genre_code varchar(40) NOT NULL,
    CONSTRAINT uq_music_artist_genre_artist_genre UNIQUE (artist_id, genre_code)
);

CREATE INDEX ix_music_artist_genre_genre_code ON music_artist_genre (genre_code);

-- -----------------------------------------------------------------------------
-- 릴리스와 수록곡
-- -----------------------------------------------------------------------------

CREATE TABLE music_release (
    id                    uuid NOT NULL,
    artist_id             uuid NOT NULL,
    owner_creator_id      uuid NOT NULL,
    title                 varchar(200) NOT NULL,
    release_type          varchar(255) NOT NULL,
    genre_code            varchar(40),
    description           text,
    cover_object_key      varchar(255),
    cover_checksum_sha256 char(64),
    is_explicit           boolean NOT NULL DEFAULT false,
    status                varchar(255) NOT NULL,
    release_at            timestamptz,
    published_at          timestamptz,
    revision              bigint NOT NULL DEFAULT 0,
    created_at            timestamptz NOT NULL,
    updated_at            timestamptz NOT NULL,
    CONSTRAINT pk_music_release PRIMARY KEY (id),
    CONSTRAINT ck_music_release_scheduled_has_release_at CHECK (status <> 'SCHEDULED' OR release_at IS NOT NULL),
    CONSTRAINT ck_music_release_published_has_cover CHECK (status NOT IN ('PUBLISHED', 'HIDDEN', 'TAKEN_DOWN') OR (published_at IS NOT NULL AND cover_object_key IS NOT NULL)),
    CONSTRAINT ck_music_release_cover_pair CHECK (num_nonnulls(cover_object_key, cover_checksum_sha256) IN (0, 2)),
    CONSTRAINT ck_music_release_release_type CHECK (release_type IN ('SINGLE', 'EP', 'ALBUM')),
    CONSTRAINT ck_music_release_status CHECK (status IN ('DRAFT', 'SCHEDULED', 'PUBLISHED', 'HIDDEN', 'TAKEN_DOWN'))
);

CREATE INDEX ix_music_release_artist_status ON music_release (artist_id, status);
CREATE INDEX ix_music_release_status_release_at ON music_release (status, release_at);
CREATE INDEX ix_music_release_owner_creator ON music_release (owner_creator_id);

CREATE TABLE music_release_track (
    release_id uuid NOT NULL,
    disc_no    smallint NOT NULL DEFAULT 1,
    track_no   smallint NOT NULL,
    track_id   uuid NOT NULL,
    CONSTRAINT pk_music_release_track PRIMARY KEY (release_id, disc_no, track_no),
    CONSTRAINT ck_music_release_track_positive_no CHECK (disc_no > 0 AND track_no > 0)
);

CREATE UNIQUE INDEX uq_music_release_track_release_track ON music_release_track (release_id, track_id);
CREATE INDEX ix_music_release_track_track ON music_release_track (track_id);

-- -----------------------------------------------------------------------------
-- 트랙, 크레딧, 가격 버전
-- -----------------------------------------------------------------------------

CREATE TABLE music_track (
    id                       uuid NOT NULL,
    owner_creator_id         uuid NOT NULL,
    primary_artist_id        uuid NOT NULL,
    title                    varchar(200) NOT NULL,
    isrc                     char(12),
    language                 varchar(8),
    genre_code               varchar(40),
    lyrics                   text,
    is_explicit              boolean NOT NULL DEFAULT false,
    ai_disclosure            varchar(255) NOT NULL,
    status                   varchar(255) NOT NULL,
    current_audio_version_id uuid,
    current_price_version_id uuid,
    published_at             timestamptz,
    revision                 bigint NOT NULL DEFAULT 0,
    created_at               timestamptz NOT NULL,
    updated_at               timestamptz NOT NULL,
    CONSTRAINT pk_music_track PRIMARY KEY (id),
    CONSTRAINT uq_music_track_isrc UNIQUE (isrc),
    CONSTRAINT ck_music_track_isrc_format CHECK (isrc IS NULL OR isrc ~ '^[A-Z]{2}[A-Z0-9]{3}[0-9]{7}$'),
    CONSTRAINT ck_music_track_lyrics_length CHECK (lyrics IS NULL OR char_length(lyrics) <= 20000),
    CONSTRAINT ck_music_track_listed_has_versions CHECK (status NOT IN ('SCHEDULED', 'PUBLISHED', 'HIDDEN') OR (current_audio_version_id IS NOT NULL AND current_price_version_id IS NOT NULL)),
    CONSTRAINT ck_music_track_published_has_published_at CHECK (status NOT IN ('PUBLISHED', 'HIDDEN', 'TAKEN_DOWN') OR published_at IS NOT NULL),
    CONSTRAINT ck_music_track_ai_disclosure CHECK (ai_disclosure IN ('DECLARED_AI', 'NOT_DECLARED')),
    CONSTRAINT ck_music_track_status CHECK (status IN ('DRAFT', 'SCHEDULED', 'PUBLISHED', 'HIDDEN', 'TAKEN_DOWN'))
);

CREATE INDEX ix_music_track_primary_artist_status ON music_track (primary_artist_id, status);
CREATE INDEX ix_music_track_owner_creator ON music_track (owner_creator_id);

CREATE TABLE music_track_credit (
    id           uuid NOT NULL,
    track_id     uuid NOT NULL,
    role         varchar(255) NOT NULL,
    display_name varchar(100) NOT NULL,
    artist_id    uuid,
    sort_order   smallint NOT NULL DEFAULT 0,
    CONSTRAINT pk_music_track_credit PRIMARY KEY (id),
    CONSTRAINT ck_music_track_credit_role CHECK (role IN ('LYRICIST', 'COMPOSER', 'ARRANGER', 'VOCALIST', 'PERFORMER', 'PRODUCER', 'MIXING_ENGINEER', 'MASTERING_ENGINEER', 'FEATURED_ARTIST'))
);

CREATE UNIQUE INDEX uq_music_track_credit_track_role_name ON music_track_credit (track_id, role, display_name);

CREATE TABLE music_track_price_version (
    id                    uuid NOT NULL,
    track_id              uuid NOT NULL,
    price_amount          numeric(19,2) NOT NULL,
    currency              varchar(255) NOT NULL,
    policy_version_id     uuid NOT NULL,
    effective_at          timestamptz NOT NULL,
    created_by_creator_id uuid NOT NULL,
    CONSTRAINT pk_music_track_price_version PRIMARY KEY (id),
    CONSTRAINT ck_music_track_price_version_min_price CHECK (price_amount >= 100),
    CONSTRAINT ck_music_track_price_version_currency CHECK (currency IN ('KRW'))
);

CREATE UNIQUE INDEX uq_music_track_price_version_track_effective_at ON music_track_price_version (track_id, effective_at);

-- -----------------------------------------------------------------------------
-- 음원 버전, 재생본, 권리 확인
-- -----------------------------------------------------------------------------

CREATE TABLE music_audio_version (
    id                         uuid NOT NULL,
    track_id                   uuid NOT NULL,
    version_no                 integer NOT NULL,
    status                     varchar(255) NOT NULL,
    upload_object_key          varchar(255) NOT NULL,
    upload_expires_at          timestamptz NOT NULL,
    declared_size_bytes        bigint NOT NULL,
    source_object_key          varchar(255),
    source_checksum_sha256     char(64),
    detected_format            varchar(16),
    sample_rate_hz             integer,
    bit_depth                  smallint,
    channels                   smallint,
    duration_ms                integer,
    integrated_lufs            numeric(5,2),
    true_peak_dbtp             numeric(5,2),
    playback_gain_db           numeric(5,2),
    preview_start_ms           integer NOT NULL,
    preview_duration_ms        integer NOT NULL,
    waveform_object_key        varchar(255),
    fingerprint                integer[],
    duplicate_of_track_id      uuid,
    duplicate_review_status    varchar(255),
    duplicate_reviewed_at      timestamptz,
    self_duplicate_of_track_id uuid,
    rejection_reason           varchar(255),
    attempt_count              smallint NOT NULL DEFAULT 0,
    last_error                 varchar(500),
    created_at                 timestamptz NOT NULL,
    ready_at                   timestamptz,
    CONSTRAINT pk_music_audio_version PRIMARY KEY (id),
    CONSTRAINT ck_music_audio_version_version_no CHECK (version_no > 0),
    CONSTRAINT ck_music_audio_version_declared_size CHECK (declared_size_bytes > 0 AND declared_size_bytes <= 524288000),
    CONSTRAINT ck_music_audio_version_preview_range CHECK (preview_start_ms >= 0 AND preview_duration_ms BETWEEN 15000 AND 60000),
    CONSTRAINT ck_music_audio_version_duration_preview CHECK (duration_ms IS NULL OR (duration_ms BETWEEN 30000 AND 1200000 AND preview_start_ms + preview_duration_ms <= duration_ms AND preview_duration_ms * 2 <= duration_ms)),
    CONSTRAINT ck_music_audio_version_sample_rate CHECK (sample_rate_hz IS NULL OR sample_rate_hz BETWEEN 44100 AND 192000),
    CONSTRAINT ck_music_audio_version_channels CHECK (channels IS NULL OR channels IN (1, 2)),
    CONSTRAINT ck_music_audio_version_ready_fields CHECK (status <> 'READY' OR (source_object_key IS NOT NULL AND source_checksum_sha256 IS NOT NULL AND detected_format IS NOT NULL AND sample_rate_hz IS NOT NULL AND channels IS NOT NULL AND duration_ms IS NOT NULL AND integrated_lufs IS NOT NULL AND true_peak_dbtp IS NOT NULL AND playback_gain_db IS NOT NULL AND fingerprint IS NOT NULL AND ready_at IS NOT NULL)),
    CONSTRAINT ck_music_audio_version_rejected_reason CHECK (status <> 'REJECTED' OR rejection_reason IS NOT NULL),
    CONSTRAINT ck_music_audio_version_duplicate_pair CHECK ((duplicate_of_track_id IS NULL) = (duplicate_review_status IS NULL)),
    CONSTRAINT ck_music_audio_version_duplicate_reviewed CHECK (duplicate_review_status IS NULL OR duplicate_review_status = 'PENDING' OR duplicate_reviewed_at IS NOT NULL),
    CONSTRAINT ck_music_audio_version_duplicate_not_self CHECK ((duplicate_of_track_id IS NULL OR duplicate_of_track_id <> track_id) AND (self_duplicate_of_track_id IS NULL OR self_duplicate_of_track_id <> track_id)),
    CONSTRAINT ck_music_audio_version_status CHECK (status IN ('UPLOAD_PENDING', 'UPLOADED', 'VALIDATING', 'TRANSCODING', 'READY', 'REJECTED', 'FAILED')),
    CONSTRAINT ck_music_audio_version_duplicate_review_status CHECK (duplicate_review_status IN ('PENDING', 'CLEARED', 'CONFIRMED')),
    CONSTRAINT ck_music_audio_version_rejection_reason CHECK (rejection_reason IN ('UNSUPPORTED_FORMAT', 'CORRUPTED_FILE', 'DURATION_OUT_OF_RANGE', 'FILE_TOO_LARGE', 'UNSUPPORTED_AUDIO_SPEC', 'UPLOAD_EXPIRED'))
);

CREATE UNIQUE INDEX uq_music_audio_version_track_version_no ON music_audio_version (track_id, version_no);
CREATE INDEX ix_music_audio_version_status_created_at ON music_audio_version (status, created_at);
CREATE INDEX ix_music_audio_version_duplicate_pending ON music_audio_version (created_at) WHERE duplicate_review_status = 'PENDING';
CREATE INDEX ix_music_audio_version_duration ON music_audio_version (duration_ms);

CREATE TABLE music_audio_rendition (
    id                  uuid NOT NULL,
    audio_version_id    uuid NOT NULL,
    kind                varchar(255) NOT NULL,
    codec               varchar(16) NOT NULL,
    bitrate_kbps        integer NOT NULL,
    manifest_object_key varchar(255) NOT NULL,
    path_prefix         varchar(255) NOT NULL,
    encrypted           boolean NOT NULL,
    key_object_key      varchar(255),
    segment_duration_ms integer NOT NULL,
    total_bytes         bigint NOT NULL,
    created_at          timestamptz NOT NULL,
    CONSTRAINT pk_music_audio_rendition PRIMARY KEY (id),
    CONSTRAINT ck_music_audio_rendition_kind_encryption CHECK ((kind = 'FULL' AND encrypted AND key_object_key IS NOT NULL) OR (kind = 'PREVIEW' AND NOT encrypted AND key_object_key IS NULL)),
    CONSTRAINT ck_music_audio_rendition_kind CHECK (kind IN ('FULL', 'PREVIEW'))
);

CREATE UNIQUE INDEX uq_music_audio_rendition_version_kind_bitrate ON music_audio_rendition (audio_version_id, kind, bitrate_kbps);

CREATE TABLE music_rights_declaration (
    id                       uuid NOT NULL,
    audio_version_id         uuid NOT NULL,
    track_id                 uuid NOT NULL,
    declared_by_creator_id   uuid NOT NULL,
    owns_composition_rights  boolean NOT NULL,
    trust_society            varchar(255) NOT NULL,
    owns_recording_rights    boolean NOT NULL,
    uses_third_party_samples boolean NOT NULL,
    samples_cleared          boolean,
    released_elsewhere       boolean NOT NULL,
    prior_release_ack_at     timestamptz,
    policy_version_id        uuid NOT NULL,
    declared_at              timestamptz NOT NULL,
    CONSTRAINT pk_music_rights_declaration PRIMARY KEY (id),
    CONSTRAINT ck_music_rights_declaration_samples_cleared CHECK ((uses_third_party_samples AND samples_cleared IS NOT NULL) OR (NOT uses_third_party_samples AND samples_cleared IS NULL)),
    CONSTRAINT ck_music_rights_declaration_prior_release_ack CHECK (NOT released_elsewhere OR prior_release_ack_at IS NOT NULL),
    CONSTRAINT ck_music_rights_declaration_trust_society CHECK (trust_society IN ('NONE', 'KOMCA', 'KOSCAP', 'OTHER'))
);

CREATE UNIQUE INDEX uq_music_rights_declaration_version_declared_at ON music_rights_declaration (audio_version_id, declared_at);

-- -----------------------------------------------------------------------------
-- 재생 자격
-- -----------------------------------------------------------------------------

CREATE TABLE music_playback_eligibility (
    user_id             uuid NOT NULL,
    track_id            uuid NOT NULL,
    source              varchar(255) NOT NULL,
    source_ref_id       uuid NOT NULL,
    status              varchar(255) NOT NULL,
    granted_at          timestamptz NOT NULL,
    suspended_at        timestamptz,
    revoked_at          timestamptz,
    delivery_started_at timestamptz,
    last_event_id       uuid NOT NULL,
    last_event_sequence bigint NOT NULL,
    updated_at          timestamptz NOT NULL,
    CONSTRAINT pk_music_playback_eligibility PRIMARY KEY (user_id, track_id),
    CONSTRAINT ck_music_playback_eligibility_suspended_at CHECK (status <> 'SUSPENDED' OR suspended_at IS NOT NULL),
    CONSTRAINT ck_music_playback_eligibility_revoked_at CHECK (status <> 'REVOKED' OR revoked_at IS NOT NULL),
    CONSTRAINT ck_music_playback_eligibility_source CHECK (source IN ('PURCHASE', 'ADMIN_GRANT')),
    CONSTRAINT ck_music_playback_eligibility_status CHECK (status IN ('ACTIVE', 'SUSPENDED', 'REVOKED'))
);

CREATE UNIQUE INDEX uq_music_playback_eligibility_source_ref ON music_playback_eligibility (source_ref_id);

-- -----------------------------------------------------------------------------
-- 재생 허가
-- -----------------------------------------------------------------------------

CREATE TABLE music_playback_grant (
    id               uuid NOT NULL,
    user_id          uuid NOT NULL,
    track_id         uuid NOT NULL,
    audio_version_id uuid NOT NULL,
    scope            varchar(255) NOT NULL,
    resource_path    varchar(255) NOT NULL,
    issued_at        timestamptz NOT NULL,
    expires_at       timestamptz NOT NULL,
    CONSTRAINT pk_music_playback_grant PRIMARY KEY (id),
    CONSTRAINT ck_music_playback_grant_expiry CHECK (expires_at > issued_at AND expires_at <= issued_at + interval '3 hours'),
    CONSTRAINT ck_music_playback_grant_scope CHECK (scope IN ('FULL', 'OWNER_CHECK', 'ADMIN_REVIEW'))
);

CREATE INDEX ix_music_playback_grant_user_track_issued_at ON music_playback_grant (user_id, track_id, issued_at);
CREATE INDEX ix_music_playback_grant_issued_at ON music_playback_grant (issued_at);

-- -----------------------------------------------------------------------------
-- FK (같은 DB 안의 참조만)
-- -----------------------------------------------------------------------------

ALTER TABLE music_artist_genre ADD CONSTRAINT fk_music_artist_genre_artist_id FOREIGN KEY (artist_id) REFERENCES music_artist (id) ON DELETE CASCADE DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE music_artist_genre ADD CONSTRAINT fk_music_artist_genre_genre_code FOREIGN KEY (genre_code) REFERENCES music_genre (code) DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE music_release ADD CONSTRAINT fk_music_release_artist_id FOREIGN KEY (artist_id) REFERENCES music_artist (id) DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE music_release ADD CONSTRAINT fk_music_release_genre_code FOREIGN KEY (genre_code) REFERENCES music_genre (code) DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE music_release_track ADD CONSTRAINT fk_music_release_track_release_id FOREIGN KEY (release_id) REFERENCES music_release (id) ON DELETE CASCADE DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE music_release_track ADD CONSTRAINT fk_music_release_track_track_id FOREIGN KEY (track_id) REFERENCES music_track (id) DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE music_track ADD CONSTRAINT fk_music_track_primary_artist_id FOREIGN KEY (primary_artist_id) REFERENCES music_artist (id) DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE music_track ADD CONSTRAINT fk_music_track_genre_code FOREIGN KEY (genre_code) REFERENCES music_genre (code) DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE music_track ADD CONSTRAINT fk_music_track_current_audio_version_id FOREIGN KEY (current_audio_version_id) REFERENCES music_audio_version (id) DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE music_track ADD CONSTRAINT fk_music_track_current_price_version_id FOREIGN KEY (current_price_version_id) REFERENCES music_track_price_version (id) DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE music_track_credit ADD CONSTRAINT fk_music_track_credit_track_id FOREIGN KEY (track_id) REFERENCES music_track (id) ON DELETE CASCADE DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE music_track_credit ADD CONSTRAINT fk_music_track_credit_artist_id FOREIGN KEY (artist_id) REFERENCES music_artist (id) DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE music_track_price_version ADD CONSTRAINT fk_music_track_price_version_track_id FOREIGN KEY (track_id) REFERENCES music_track (id) DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE music_audio_version ADD CONSTRAINT fk_music_audio_version_track_id FOREIGN KEY (track_id) REFERENCES music_track (id) DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE music_audio_version ADD CONSTRAINT fk_music_audio_version_duplicate_of_track_id FOREIGN KEY (duplicate_of_track_id) REFERENCES music_track (id) DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE music_audio_version ADD CONSTRAINT fk_music_audio_version_self_duplicate_of_track_id FOREIGN KEY (self_duplicate_of_track_id) REFERENCES music_track (id) DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE music_audio_rendition ADD CONSTRAINT fk_music_audio_rendition_audio_version_id FOREIGN KEY (audio_version_id) REFERENCES music_audio_version (id) ON DELETE CASCADE DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE music_rights_declaration ADD CONSTRAINT fk_music_rights_declaration_audio_version_id FOREIGN KEY (audio_version_id) REFERENCES music_audio_version (id) DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE music_rights_declaration ADD CONSTRAINT fk_music_rights_declaration_track_id FOREIGN KEY (track_id) REFERENCES music_track (id) DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE music_playback_eligibility ADD CONSTRAINT fk_music_playback_eligibility_track_id FOREIGN KEY (track_id) REFERENCES music_track (id) DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE music_playback_grant ADD CONSTRAINT fk_music_playback_grant_track_id FOREIGN KEY (track_id) REFERENCES music_track (id) DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE music_playback_grant ADD CONSTRAINT fk_music_playback_grant_audio_version_id FOREIGN KEY (audio_version_id) REFERENCES music_audio_version (id) DEFERRABLE INITIALLY IMMEDIATE;

-- -----------------------------------------------------------------------------
-- 테이블 설명
-- -----------------------------------------------------------------------------

COMMENT ON TABLE music_genre IS '용어: 장르(Genre). 운영이 관리하는 기준 정보. 아티스트·릴리스·트랙은 장르를 코드 값(GenreCode VO)으로만 가진다. 행을 지우지 않고 is_active로 끈다. 웹소설의 장르(series.genre)와 목록을 공유하지 않는다(BR-M22).';
COMMENT ON TABLE music_artist IS '용어: 아티스트(Artist). 창작자 한 명이 솔로·밴드 등 여러 활동명을 가질 수 있다. 수익 귀속은 owner_creator_id. 장르는 여러 개를 가질 수 있어 music_artist_genre에 둔다.';
COMMENT ON TABLE music_artist_genre IS '용어: 아티스트 장르. 아티스트는 여러 장르에 걸쳐 활동할 수 있어 컬럼이 아니라 행으로 둔다. Artist 애그리거트 안의 값 목록(GenreCode)이라 식별자와 순서가 없다. 아티스트당 최대 3개(domain 검증). 릴리스·트랙은 대표 장르 하나를 genre_code 컬럼으로 가진다.';
COMMENT ON TABLE music_release IS '용어: 릴리스(Release). 싱글·EP·정규를 포함하는 발매 단위. 트랙리스트(music_release_track)와 함께 한 애그리거트. 발매하려면 수록 트랙 전부가 READY 음원 버전·가격·권리 확인을 가져야 한다. AI 표시는 저장하지 않고 수록 트랙의 ai_disclosure에서 계산한다(BR-M20).';
COMMENT ON TABLE music_release_track IS '용어: 수록곡(ReleaseTrack). Release 애그리거트 내부 엔터티. 번호가 디스크별 1부터 연속인지는 domain이 검증한다.';
COMMENT ON TABLE music_track IS '용어: 트랙(Track). 판매·소장·재생의 최소 단위. 여러 릴리스에 수록될 수 있다. 크레딧·가격 버전을 내부에 가진다. 음원 버전은 처리 수명이 달라 별도 애그리거트로 두고 ID로 참조한다.';
COMMENT ON TABLE music_track_credit IS '용어: 크레딧(TrackCredit). 표기용. 수익 분배 비율은 두지 않는다(Split은 후속).';
COMMENT ON TABLE music_track_price_version IS '용어: 트랙 가격(TrackPriceVersion). 수정하지 않고 새 버전을 추가한다. 장바구니 담기는 가격 예약이 아니며 주문 시점에 최신 버전을 다시 확인한다.';
COMMENT ON TABLE music_audio_version IS '용어: 음원 버전(AudioVersion). 원본 1개와 파생물·측정값의 묶음. 상태는 워커가 비동기로 전이시킨다. READY 이후 원본·측정값·재생본은 바뀌지 않으며 리마스터·미리듣기 구간 변경은 새 버전으로 처리한다. READY 뒤에 바뀌는 것은 관리자의 중복 검토 결과뿐이다.';
COMMENT ON TABLE music_audio_rendition IS '용어: 재생본(Rendition). AudioVersion 애그리거트 내부 엔터티. 원본을 변환해 만든 실제 재생용 HLS 묶음이며 TRANSCODING 단계에서만 추가된다.';
COMMENT ON TABLE music_rights_declaration IS '용어: 권리 확인(RightsDeclaration). AudioVersion 애그리거트 내부 엔터티. 고치지 않고 다시 내면 새 행이 생기며 가장 최근 것이 유효하다. 발매 조건(BR-M05·BR-M18): owns_composition_rights AND owns_recording_rights AND trust_society = NONE AND (샘플 미사용 OR samples_cleared) AND (재등록이면 prior_release_ack_at). 플랫폼은 권리를 갖지 않고 중개만 한다(MD-04).';
COMMENT ON TABLE music_playback_eligibility IS '용어: 재생 자격(PlaybackEligibility). 주문 도메인 소장 이용권(PermanentEntitlement)의 사본(read model). 주문 서버 장애 중에도 전곡 재생 판정을 할 수 있게 한다. FULL 허가 발급과 환불 정지는 이 행을 잠가 직렬화한다. 창작자 확인 재생(OWNER_CHECK)과 관리자 검토 재생(ADMIN_REVIEW)은 이 테이블을 쓰지 않는다.';
COMMENT ON TABLE music_playback_grant IS '용어: 재생 허가(PlaybackGrant). 변경하지 않는 발급 기록. FULL은 재생 자격 ACTIVE인 소장자에게, OWNER_CHECK는 스튜디오에서 트랙 소유 창작자에게, ADMIN_REVIEW는 관리자 화면에서 검토 맥락이 있는 버전에 대해 관리자에게 발급한다(BR-M08·BR-M19·BR-M21). 미리듣기는 공개 경로라 기록하지 않는다. 공식 재생수·정산 기여로 쓰지 않으며 OWNER_CHECK와 ADMIN_REVIEW는 참고 지표에서도 뺀다(D-06·D-07).';
