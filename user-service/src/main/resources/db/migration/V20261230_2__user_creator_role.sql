-- 기존 회원은 일반 회원으로 유지한다. 창작자는 독자 역할도 유지한다.
ALTER TABLE users ADD COLUMN roles varchar(255) ARRAY DEFAULT ARRAY['USER'] NOT NULL;
ALTER TABLE users ADD CONSTRAINT ck_users_roles
    CHECK (roles = CAST(ARRAY['USER'] AS varchar(255) ARRAY)
        OR roles = CAST(ARRAY['USER', 'CREATOR'] AS varchar(255) ARRAY));
