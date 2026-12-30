/**
 * domain 계층 — 엔터티·VO, 업무 규칙·불변 조건·상태 전이.
 *
 * <p>HTTP 요청 객체, ORM 저장 세부, OAuth·PG·메일 SDK에 종속되지 않는다.
 *
 * <p>책임: 회원 상태·역할, 창작자 프로필, 찜·팔로우, 회원 간 차단, 회원 신고, 관리자 제재.
 *
 * <p>ERD v1.16 설계 영역: 계정과 권리(01).
 *
 * <p>회원 테이블은 PostgreSQL 17 예약어인 {@code user}를 피하기 위해 {@code users}를 쓴다.
 * <p>추가 예정 테이블: creator, series_favorite, creator_follow, user_block, user_report,
 * user_report_action, user_sanction
 */
package com.subart.user.domain;
