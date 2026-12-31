/**
 * domain 계층 — 엔터티·VO, 업무 규칙·불변 조건·상태 전이.
 *
 * <p>HTTP 요청 객체, ORM 저장 세부, OAuth·PG·메일 SDK에 종속되지 않는다.
 *
 * <p>{@code User}와 {@code Creator}는 각각 독립적인 애그리거트 루트다.
 * {@code User}는 회원 계정, 상태, 역할과 프로필을 관리한다.
 * {@code Creator}는 회원 ID로 계정을 참조하며 MVP에서 본인 작품의 판매자 역할도 수행한다.
 *
 * <p>ERD v1.16 설계 영역: 계정과 권리(01).
 *
 * <p>회원 테이블은 PostgreSQL 17 예약어인 {@code user}를 피하기 위해 {@code users}를 쓴다.
 * <p>현재 소유 테이블: {@code users}, {@code creator}.
 * <p>추가 예정 테이블: creator_follow, user_block, user_report,
 * user_report_action, user_sanction
 */
package com.subart.user.domain;
