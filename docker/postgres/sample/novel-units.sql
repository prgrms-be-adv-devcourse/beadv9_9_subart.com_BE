-- 로컬 개발용 소설 회차 예시. 회차를 등록하고 공개하는 API가 생기기 전까지 주문 쪽이 회차 조회를 시험할 때 쓴다.
-- 자동으로 실행되지 않는다. content-service를 한 번 띄워 테이블을 만든 뒤 저장소 루트에서 직접 넣는다. 여러 번 실행해도 같은 상태가 된다.
--   docker compose exec -T postgres psql -U subart -d subart_content -v ON_ERROR_STOP=1 < docker/postgres/sample/novel-units.sql
--
-- 창작자 7의 작품 하나, 시즌 1(1화까지 무료). id는 새로 등록하는 데이터와 겹치지 않게 9000번대를 쓴다.
--   9001  1화  공개, 무료, 500원       onSale=false
--   9002  2화  공개, 700원             onSale=true
--   9003  3화  공개, 500원             onSale=true
--   9004  4화  관리자가 중단, 700원    onSale=false
--   9005  5화  작가가 내림, 700원      onSale=false
--   9006  6화  작성 중, 700원          onSale=false
-- 회차는 앞 번호부터 차례로 공개하므로(ND-23) 작성 중인 회차가 마지막이다.
--
-- 본문 읽기(GET /units/{unitId}/content)까지 시험하려면 원고 파일도 넣는다. 여섯 회차가 같은 샘플 EPUB을 쓴다.
--   bash docker/novel/sample/copy-sample-epub.sh

BEGIN;

INSERT INTO novel_series (id, owner_creator_id, title, genre_id, serialization_status, created_at, updated_at)
VALUES (9001, 7, '달빛 여관', (SELECT id FROM novel_genre WHERE code = 'fantasy'), 'ONGOING', now(), now())
ON CONFLICT (id) DO NOTHING;

INSERT INTO novel_season (id, series_id, season_no, free_through_episode_no, created_at, updated_at)
VALUES (9001, 9001, 1, 1, now(), now())
ON CONFLICT (id) DO NOTHING;

-- 회차와 버전은 서로 가리킨다. 회차를 작성 중으로 넣고, 버전을 넣은 뒤, 아래에서 공개한다.
INSERT INTO novel_unit (id, season_id, episode_no, title, rental_price_amount, status, created_at, updated_at)
VALUES (9001, 9001, 1, '첫 손님', 500, 'DRAFT', now(), now()),
       (9002, 9001, 2, '두 번째 밤', 700, 'DRAFT', now(), now()),
       (9003, 9001, 3, '빈 방', 500, 'DRAFT', now(), now()),
       (9004, 9001, 4, '열쇠', 700, 'DRAFT', now(), now()),
       (9005, 9001, 5, '새벽', 700, 'DRAFT', now(), now()),
       (9006, 9001, 6, '체크아웃', 700, 'DRAFT', now(), now())
ON CONFLICT (id) DO NOTHING;

-- 원고는 docker/novel/sample/sample.epub이다. 해시, 크기, 글자 수는 그 파일의 값이다.
-- 전에 형식만 맞춘 값으로 넣어 둔 행도 이 값으로 고친다.
INSERT INTO novel_unit_version (id, unit_id, version_no, source_object_key, source_checksum_sha256, source_size_bytes,
                                epub_version, inspector_version, character_count, ai_disclosure, created_at)
SELECT id, id, 1, 'novel/epub/sample-' || id || '.epub',
       '3c4660d5797d0f884a41f00b76004ba7ceca926724b7cef68e2b5ee7a8465c96', 1997, '3.0', '1', 249, 'NOT_DECLARED', now()
FROM novel_unit WHERE id BETWEEN 9001 AND 9006
ON CONFLICT (id) DO UPDATE
SET source_checksum_sha256 = EXCLUDED.source_checksum_sha256,
    source_size_bytes = EXCLUDED.source_size_bytes,
    character_count = EXCLUDED.character_count;

UPDATE novel_unit AS u
SET status = v.status,
    rental_price_amount = v.price,
    published_version_id = CASE WHEN v.status = 'DRAFT' THEN NULL ELSE u.id END,
    published_at = CASE WHEN v.status = 'DRAFT' THEN NULL ELSE coalesce(u.published_at, now()) END
FROM (VALUES (9001, 'PUBLISHED', 500),
             (9002, 'PUBLISHED', 700),
             (9003, 'PUBLISHED', 500),
             (9004, 'TAKEN_DOWN', 700),
             (9005, 'HIDDEN', 700),
             (9006, 'DRAFT', 700)) AS v (id, status, price)
WHERE u.id = v.id;

COMMIT;
