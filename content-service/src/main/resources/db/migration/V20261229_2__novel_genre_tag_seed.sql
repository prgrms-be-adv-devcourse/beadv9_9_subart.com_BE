-- 소설 장르와 태그의 초기 목록 (content-service, DB subart_content)
--
-- 2026-12-29에 정한 장르 13개와 태그 20개를 넣는다(이슈 #67).
-- 이 파일은 적용된 뒤에는 고치지 않는다. 더하거나 이름을 바꾸거나 끄는 것은 새 마이그레이션이나 관리자 기능으로 한다.
-- 코드는 한번 정하면 바꾸지 않는다. 화면 이름과 순서는 바꿀 수 있다.
--
-- sort_order는 10씩 띄워 사이에 넣을 자리를 두었다. 장르의 etc는 맨 뒤에 오도록 990이다.

INSERT INTO novel_genre (code, display_name, sort_order, is_active, created_at, updated_at) VALUES
    ('fantasy',          '판타지',          10,  true, now(), now()),
    ('modern_fantasy',   '현대 판타지',     20,  true, now(), now()),
    ('martial_arts',     '무협',            30,  true, now(), now()),
    ('romance',          '로맨스',          40,  true, now(), now()),
    ('romance_fantasy',  '로맨스 판타지',   50,  true, now(), now()),
    ('bl',               'BL',              60,  true, now(), now()),
    ('mystery_thriller', '미스터리·스릴러', 70,  true, now(), now()),
    ('sf',               'SF',              80,  true, now(), now()),
    ('horror',           '공포',            90,  true, now(), now()),
    ('drama',            '드라마',          100, true, now(), now()),
    ('historical',       '역사',            110, true, now(), now()),
    ('light_novel',      '라이트노벨',      120, true, now(), now()),
    ('etc',              '기타',            990, true, now(), now());

INSERT INTO novel_tag (code, display_name, sort_order, is_active, created_at, updated_at) VALUES
    ('regression',        '회귀',        10,  true, now(), now()),
    ('possession',        '빙의',        20,  true, now(), now()),
    ('reincarnation',     '환생',        30,  true, now(), now()),
    ('isekai',            '이세계',      40,  true, now(), now()),
    ('hunter',            '헌터',        50,  true, now(), now()),
    ('academy',           '아카데미',    60,  true, now(), now()),
    ('game_system',       '게임 시스템', 70,  true, now(), now()),
    ('overpowered',       '먼치킨',      80,  true, now(), now()),
    ('growth',            '성장',        90,  true, now(), now()),
    ('revenge',           '복수',        100, true, now(), now()),
    ('survival',          '생존',        110, true, now(), now()),
    ('war',               '전쟁',        120, true, now(), now()),
    ('court',             '궁중',        130, true, now(), now()),
    ('contract_marriage', '계약 결혼',   140, true, now(), now()),
    ('office',            '오피스',      150, true, now(), now()),
    ('school',            '학원',        160, true, now(), now()),
    ('childcare',         '육아',        170, true, now(), now()),
    ('healing',           '힐링',        180, true, now(), now()),
    ('comedy',            '코미디',      190, true, now(), now()),
    ('detective',         '추리',        200, true, now(), now());
