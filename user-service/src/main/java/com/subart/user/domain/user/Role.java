package com.subart.user.domain.user;

// 선언 순서가 users.roles에 저장되는 순서이고, ck_users_roles 제약이 이 순서를 검사한다.
// 새 역할은 맨 뒤에 더하고 마이그레이션의 제약도 함께 고친다.
public enum Role {
    USER,
    CREATOR,
    ADMIN
}
