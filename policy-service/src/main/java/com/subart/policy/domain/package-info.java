/**
 * domain 계층 — 엔터티·VO, 업무 규칙·불변 조건·상태 전이.
 *
 * <p>HTTP 요청 객체, ORM 저장 세부, OAuth·PG·메일 SDK에 종속되지 않는다.
 *
 * <p>책임: 정책 버전(거래·신고·정산에 적용한 불변 규칙과 시행 시점), 감사 기록.
 *
 * <p>ERD v1.16 설계 영역: 공통 기록(06) 중 정책 버전·감사 기록.
 *
 * <p>소유 테이블: policy_versions, audit_events
 */
package com.subart.policy.domain;
