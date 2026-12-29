-- 소설 도메인 기준 테이블 (content-service, DB subart_content)
--
-- 작품을 등록하고 공개하는 데 필요한 테이블 8개를 만든다(이슈 #67). 설계 기준은 novel/novel-erd.dbml이다.
--   novel_genre, novel_tag, novel_series, novel_series_tag, novel_season,
--   novel_unit, novel_unit_version, novel_change_history
-- 나머지 소설 테이블(열람 자격, 댓글, 리뷰, 배너, 통계)은 그 기능을 만드는 이슈에서 더한다.
--
-- 규칙 (음악 기준 테이블과 같다)
--   * 적용된 마이그레이션 파일은 고치지 않는다. 바꿀 것은 새 버전 파일로 더한다.
--   * enum 컬럼은 varchar(255)와 CHECK다. 허용값의 기준은 Java enum이고, CHECK 이름은 ck_<테이블>_<컬럼>이다.
--   * 다른 서비스의 테이블을 가리키는 컬럼(owner_creator_id, actor_user_id)에는 FK를 두지 않는다.
--   * FK는 모두 DEFERRABLE INITIALLY IMMEDIATE다. 기본은 문장마다 검사하고, 필요한 트랜잭션에서만 미룰 수 있다.
--   * novel_unit과 novel_unit_version은 서로 가리키므로 FK를 테이블을 모두 만든 뒤에 건다.

-- -----------------------------------------------------------------------------
-- 장르와 태그 (기준 정보)
-- -----------------------------------------------------------------------------

CREATE TABLE novel_genre (
    code         varchar(40) NOT NULL,
    display_name varchar(60) NOT NULL,
    sort_order   smallint NOT NULL DEFAULT 0,
    is_active    boolean NOT NULL DEFAULT true,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz NOT NULL,
    CONSTRAINT pk_novel_genre PRIMARY KEY (code),
    CONSTRAINT uq_novel_genre_display_name UNIQUE (display_name),
    CONSTRAINT ck_novel_genre_code_format CHECK (code ~ '^[a-z][a-z0-9_]{1,39}$')
);

CREATE TABLE novel_tag (
    code         varchar(40) NOT NULL,
    display_name varchar(60) NOT NULL,
    sort_order   smallint NOT NULL DEFAULT 0,
    is_active    boolean NOT NULL DEFAULT true,
    created_at   timestamptz NOT NULL,
    updated_at   timestamptz NOT NULL,
    CONSTRAINT pk_novel_tag PRIMARY KEY (code),
    CONSTRAINT uq_novel_tag_display_name UNIQUE (display_name),
    CONSTRAINT ck_novel_tag_code_format CHECK (code ~ '^[a-z][a-z0-9_]{1,39}$')
);

-- -----------------------------------------------------------------------------
-- 시리즈, 시리즈 태그, 시즌 (NovelSeries 애그리거트)
-- -----------------------------------------------------------------------------

CREATE TABLE novel_series (
    id                    uuid NOT NULL,
    owner_creator_id      uuid NOT NULL,
    title                 varchar(200) NOT NULL,
    description           text,
    genre_code            varchar(40),
    cover_object_key      varchar(255),
    cover_checksum_sha256 char(64),
    serialization_status  varchar(255) NOT NULL,
    is_explicit           boolean NOT NULL DEFAULT false,
    revision              bigint NOT NULL DEFAULT 0,
    created_at            timestamptz NOT NULL,
    updated_at            timestamptz NOT NULL,
    CONSTRAINT pk_novel_series PRIMARY KEY (id),
    CONSTRAINT ck_novel_series_cover_pair CHECK ((cover_object_key IS NULL) = (cover_checksum_sha256 IS NULL)),
    CONSTRAINT ck_novel_series_cover_checksum CHECK (cover_checksum_sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_novel_series_serialization_status CHECK (serialization_status IN ('ONGOING', 'HIATUS', 'COMPLETED'))
);

CREATE INDEX ix_novel_series_owner_creator ON novel_series (owner_creator_id);

-- 시리즈의 태그 목록(@ElementCollection). 같은 태그를 두 번 붙이지 못하게 두 컬럼이 PK다.
CREATE TABLE novel_series_tag (
    series_id uuid NOT NULL,
    tag_code  varchar(40) NOT NULL,
    CONSTRAINT pk_novel_series_tag PRIMARY KEY (series_id, tag_code)
);

CREATE INDEX ix_novel_series_tag_tag ON novel_series_tag (tag_code);

CREATE TABLE novel_season (
    id                      uuid NOT NULL,
    series_id               uuid NOT NULL,
    season_no               integer NOT NULL,
    title                   varchar(200),
    free_through_episode_no integer NOT NULL DEFAULT 1,
    created_at              timestamptz NOT NULL,
    updated_at              timestamptz NOT NULL,
    CONSTRAINT pk_novel_season PRIMARY KEY (id),
    CONSTRAINT ck_novel_season_no CHECK (season_no > 0),
    CONSTRAINT ck_novel_season_free_through CHECK (free_through_episode_no >= 0),
    CONSTRAINT ck_novel_season_first_free CHECK (season_no > 1 OR free_through_episode_no >= 1)
);

CREATE UNIQUE INDEX uq_novel_season_series_no ON novel_season (series_id, season_no);

-- -----------------------------------------------------------------------------
-- 회차와 회차 버전
-- -----------------------------------------------------------------------------

CREATE TABLE novel_unit (
    id                        uuid NOT NULL,
    season_id                 uuid NOT NULL,
    episode_no                integer NOT NULL,
    title                     varchar(200) NOT NULL,
    thumbnail_object_key      varchar(255),
    thumbnail_checksum_sha256 char(64),
    rental_price_amount       numeric(19,2),
    status                    varchar(255) NOT NULL,
    published_version_id      uuid,
    publish_at                timestamptz,
    published_at              timestamptz,
    event_sequence            bigint NOT NULL DEFAULT 0,
    revision                  bigint NOT NULL DEFAULT 0,
    created_at                timestamptz NOT NULL,
    updated_at                timestamptz NOT NULL,
    CONSTRAINT pk_novel_unit PRIMARY KEY (id),
    CONSTRAINT ck_novel_unit_episode_no CHECK (episode_no > 0),
    CONSTRAINT ck_novel_unit_thumbnail_pair CHECK ((thumbnail_object_key IS NULL) = (thumbnail_checksum_sha256 IS NULL)),
    CONSTRAINT ck_novel_unit_thumbnail_checksum CHECK (thumbnail_checksum_sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_novel_unit_rental_price_range CHECK (rental_price_amount BETWEEN 100 AND 1000),
    CONSTRAINT ck_novel_unit_rental_price_whole_won CHECK (rental_price_amount = trunc(rental_price_amount)),
    CONSTRAINT ck_novel_unit_published_version CHECK ((status = 'DRAFT') = (published_version_id IS NULL)),
    CONSTRAINT ck_novel_unit_published_at CHECK ((status IN ('DRAFT', 'SCHEDULED')) = (published_at IS NULL)),
    CONSTRAINT ck_novel_unit_publish_at CHECK (status <> 'SCHEDULED' OR publish_at IS NOT NULL),
    CONSTRAINT ck_novel_unit_status CHECK (status IN ('DRAFT', 'SCHEDULED', 'PUBLISHED', 'HIDDEN', 'TAKEN_DOWN'))
);

CREATE UNIQUE INDEX uq_novel_unit_season_episode_no ON novel_unit (season_id, episode_no);
-- 예약 공개 작업이 공개할 회차를 찾는다. 예약된 회차만 색인한다.
CREATE INDEX ix_novel_unit_publish_at ON novel_unit (publish_at) WHERE status = 'SCHEDULED';

CREATE TABLE novel_unit_version (
    id                     uuid NOT NULL,
    unit_id                uuid NOT NULL,
    version_no             integer NOT NULL,
    source_object_key      varchar(255) NOT NULL,
    source_checksum_sha256 char(64) NOT NULL,
    source_size_bytes      bigint NOT NULL,
    epub_version           varchar(8) NOT NULL,
    inspector_version      varchar(20) NOT NULL,
    character_count        integer NOT NULL,
    ai_disclosure          varchar(255) NOT NULL,
    created_at             timestamptz NOT NULL,
    CONSTRAINT pk_novel_unit_version PRIMARY KEY (id),
    CONSTRAINT ck_novel_unit_version_no CHECK (version_no > 0),
    CONSTRAINT ck_novel_unit_version_checksum CHECK (source_checksum_sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_novel_unit_version_size CHECK (source_size_bytes > 0),
    CONSTRAINT ck_novel_unit_version_character_count CHECK (character_count >= 0),
    CONSTRAINT ck_novel_unit_version_ai_disclosure CHECK (ai_disclosure IN ('DECLARED_AI', 'NOT_DECLARED'))
);

CREATE UNIQUE INDEX uq_novel_unit_version_unit_no ON novel_unit_version (unit_id, version_no);
-- 회차의 공개 버전 FK(fk_novel_unit_published_version)가 가리키는 짝이다.
CREATE UNIQUE INDEX uq_novel_unit_version_unit_id_id ON novel_unit_version (unit_id, id);
CREATE UNIQUE INDEX uq_novel_unit_version_source_key ON novel_unit_version (source_object_key);

-- -----------------------------------------------------------------------------
-- 변경 이력
-- -----------------------------------------------------------------------------

CREATE TABLE novel_change_history (
    id             uuid NOT NULL,
    target_type    varchar(255) NOT NULL,
    target_id      uuid,
    target_code    varchar(40),
    action         varchar(255) NOT NULL,
    before_data    jsonb,
    after_data     jsonb,
    actor_type     varchar(255) NOT NULL,
    actor_user_id  uuid,
    reason         text,
    correlation_id uuid NOT NULL,
    occurred_at    timestamptz NOT NULL,
    CONSTRAINT pk_novel_change_history PRIMARY KEY (id),
    CONSTRAINT ck_novel_change_history_action CHECK (action IN ('CREATED', 'UPDATED', 'DELETED', 'VERSION_ADDED', 'SCHEDULED', 'SCHEDULE_CANCELED', 'PUBLISHED', 'PUBLISHED_VERSION_CHANGED', 'HIDDEN', 'RESTORED', 'TAKEN_DOWN', 'ENDED')),
    CONSTRAINT ck_novel_change_history_target CHECK (num_nonnulls(target_id, target_code) = 1),
    CONSTRAINT ck_novel_change_history_data CHECK (num_nonnulls(before_data, after_data) >= 1),
    CONSTRAINT ck_novel_change_history_actor_user CHECK ((actor_type = 'SYSTEM') = (actor_user_id IS NULL)),
    CONSTRAINT ck_novel_change_history_admin_reason CHECK (actor_type <> 'ADMIN' OR reason IS NOT NULL),
    CONSTRAINT ck_novel_change_history_actor_type CHECK (actor_type IN ('CREATOR', 'MEMBER', 'ADMIN', 'SYSTEM')),
    CONSTRAINT ck_novel_change_history_target_type CHECK (target_type IN ('GENRE', 'TAG', 'SERIES', 'SEASON', 'UNIT', 'COMMENT', 'REVIEW', 'BANNER'))
);

CREATE INDEX ix_novel_change_history_target ON novel_change_history (target_type, target_id, occurred_at);
CREATE INDEX ix_novel_change_history_correlation ON novel_change_history (correlation_id);
CREATE INDEX ix_novel_change_history_actor ON novel_change_history (actor_user_id, occurred_at);

-- -----------------------------------------------------------------------------
-- 외래 키
-- -----------------------------------------------------------------------------

ALTER TABLE novel_series ADD CONSTRAINT fk_novel_series_genre_code FOREIGN KEY (genre_code) REFERENCES novel_genre (code) DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE novel_series_tag ADD CONSTRAINT fk_novel_series_tag_series_id FOREIGN KEY (series_id) REFERENCES novel_series (id) DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE novel_series_tag ADD CONSTRAINT fk_novel_series_tag_tag_code FOREIGN KEY (tag_code) REFERENCES novel_tag (code) DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE novel_season ADD CONSTRAINT fk_novel_season_series_id FOREIGN KEY (series_id) REFERENCES novel_series (id) DEFERRABLE INITIALLY IMMEDIATE;

ALTER TABLE novel_unit ADD CONSTRAINT fk_novel_unit_season_id FOREIGN KEY (season_id) REFERENCES novel_season (id) DEFERRABLE INITIALLY IMMEDIATE;
ALTER TABLE novel_unit_version ADD CONSTRAINT fk_novel_unit_version_unit_id FOREIGN KEY (unit_id) REFERENCES novel_unit (id) DEFERRABLE INITIALLY IMMEDIATE;
-- 공개 버전은 그 회차의 버전이어야 한다. 다른 회차의 버전 id를 넣으면 거절한다.
ALTER TABLE novel_unit ADD CONSTRAINT fk_novel_unit_published_version FOREIGN KEY (id, published_version_id) REFERENCES novel_unit_version (unit_id, id) DEFERRABLE INITIALLY IMMEDIATE;

-- -----------------------------------------------------------------------------
-- 테이블 설명
-- -----------------------------------------------------------------------------

COMMENT ON TABLE novel_genre IS '용어: 소설 장르(NovelGenre). 운영이 관리하는 기준 정보. 시리즈는 장르를 코드 값으로만 가진다. 음악의 장르(music_genre)와 목록을 공유하지 않는다(BR-N20).';
COMMENT ON TABLE novel_tag IS '용어: 소설 태그(NovelTag). 작품의 소재와 분위기를 나타내는 말의 목록. 운영이 관리하는 기준 정보이고 작가는 목록에서 고르기만 한다(BR-N44).';
COMMENT ON TABLE novel_series IS '용어: 시리즈(NovelSeries). 작품 하나. 시즌을 안에 가진다. 공개 여부는 따로 저장하지 않고, 공개된 회차가 있으면 독자에게 보인다(BR-N16).';
COMMENT ON TABLE novel_series_tag IS '용어: 시리즈 태그. NovelSeries 애그리거트 안의 값 목록(NovelTagCode)이라 식별자와 순서가 없다. 화면에는 novel_tag.sort_order 순서로 보여 준다. 시리즈마다 10개까지(domain 검증). 태그를 바꾸면 novel_series.revision도 올린다.';
COMMENT ON TABLE novel_season IS '용어: 시즌(NovelSeason). 회차를 묶는 중간 계층. 시리즈를 만들 때 시즌 1이 함께 생긴다(BR-N02). 무료 범위를 바꾸면 novel_series.revision도 올린다.';
COMMENT ON TABLE novel_unit IS '용어: 회차(NovelUnit). 공개·대여·환불의 단위. 다른 서비스가 가리키므로 공개한 뒤에는 지우지 않고 내린다(BR-N15).';
COMMENT ON TABLE novel_unit_version IS '용어: 회차 버전(NovelUnitVersion). 회차와 별개의 애그리거트다. 저장한 뒤 바뀌지 않고 계속 쌓이는 기록이라 회차(NovelUnit) 안에 넣지 않는다. 회차와는 id로만 가리킨다. EPUB 원고의 개정본. 검사를 통과한 파일만 버전이 된다. 고치지 않고 새 버전을 더한다. 새 버전을 저장해도 공개 버전은 작가가 바꿀 때만 바뀐다(BR-N12).';
COMMENT ON TABLE novel_change_history IS '용어: 변경 이력(NovelChangeHistory). 소설 데이터를 바꾼 모든 쓰기를 바뀐 데이터와 같은 트랜잭션으로 남긴다. 고치거나 지우지 않는다. 관리자가 한 일은 AuditRecorded 이벤트로 policy-service에도 보낸다.';
