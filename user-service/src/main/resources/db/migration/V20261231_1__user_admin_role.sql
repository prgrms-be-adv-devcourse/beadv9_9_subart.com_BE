-- 관리자 역할을 더한다. 관리자는 회원이며 창작자일 수도 있다.
-- 역할은 Role enum의 선언 순서(USER, CREATOR, ADMIN)로 저장한다.
-- 관리자 지정은 아직 API가 없어 DB에서 직접 한다.
ALTER TABLE users DROP CONSTRAINT ck_users_roles;
ALTER TABLE users ADD CONSTRAINT ck_users_roles
    CHECK (roles = CAST(ARRAY['USER'] AS varchar(255) ARRAY)
        OR roles = CAST(ARRAY['USER', 'CREATOR'] AS varchar(255) ARRAY)
        OR roles = CAST(ARRAY['USER', 'ADMIN'] AS varchar(255) ARRAY)
        OR roles = CAST(ARRAY['USER', 'CREATOR', 'ADMIN'] AS varchar(255) ARRAY));
