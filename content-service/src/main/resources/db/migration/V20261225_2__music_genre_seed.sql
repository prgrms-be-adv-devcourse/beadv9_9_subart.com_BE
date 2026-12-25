-- 음악 장르 초기 목록 (content-service, DB subart_content)
--
-- 2026-12-25에 확정한 15개를 넣는다(이슈 #20).
-- 마이그레이션으로 넣는 것은 이번 한 번뿐이다. 그 뒤의 추가, 이름 변경, 순서 변경, 활성 전환은
-- 관리자 API(F-M19)로 한다. 이 파일은 적용된 뒤에는 고치지 않는다.
--
-- sort_order는 10씩 띄워 사이에 넣을 자리를 두었다. etc는 맨 뒤에 오도록 990이다.

INSERT INTO music_genre (code, display_name, sort_order, is_active, created_at, updated_at) VALUES
    ('indie_rock', '인디 록',    10,  true, now(), now()),
    ('indie_pop',  '인디 팝',    20,  true, now(), now()),
    ('folk',       '포크',       30,  true, now(), now()),
    ('rock',       '록',         40,  true, now(), now()),
    ('pop',        '팝',         50,  true, now(), now()),
    ('ballad',     '발라드',     60,  true, now(), now()),
    ('rnb_soul',   'R&B·소울',   70,  true, now(), now()),
    ('hiphop',     '힙합',       80,  true, now(), now()),
    ('electronic', '일렉트로닉', 90,  true, now(), now()),
    ('ambient',    '앰비언트',   100, true, now(), now()),
    ('jazz',       '재즈',       110, true, now(), now()),
    ('classical',  '클래식',     120, true, now(), now()),
    ('gugak',      '국악',       130, true, now(), now()),
    ('ost',        'OST',        140, true, now(), now()),
    ('etc',        '기타',       990, true, now(), now());
