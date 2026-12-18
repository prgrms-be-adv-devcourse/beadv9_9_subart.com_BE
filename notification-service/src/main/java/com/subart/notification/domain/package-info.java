/**
 * domain 계층 — 엔터티·VO, 업무 규칙·불변 조건·상태 전이.
 *
 * <p>HTTP 요청 객체, ORM 저장 세부, OAuth·PG·메일 SDK에 종속되지 않는다.
 *
 * <p>책임: 수신 설정, 신고 결과 통지의 전달 상태와 중복 방지.
 *
 * <p>ERD v1.16 설계 영역: 알림(07).
 *
 * <p>소유 테이블: notification_preferences, report_notifications
 */
package com.subart.notification.domain;
