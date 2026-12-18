/**
 * domain 계층 — 엔터티·VO, 업무 규칙·불변 조건·상태 전이.
 *
 * <p>HTTP 요청 객체, ORM 저장 세부, OAuth·PG·메일 SDK에 종속되지 않는다.
 *
 * <p>책임: 감상 세션·이벤트, 이어보기 위치, 책갈피.
 *
 * <p>ERD v1.16 설계 영역: 감상 기록(04).
 *
 * <p>소유 테이블: consumption_sessions, consumption_events, consumption_progress, bookmarks
 */
package com.subart.consumption.domain;
