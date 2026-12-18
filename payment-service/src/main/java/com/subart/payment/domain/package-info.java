/**
 * domain 계층 — 엔터티·VO, 업무 규칙·불변 조건·상태 전이.
 *
 * <p>HTTP 요청 객체, ORM 저장 세부, OAuth·PG·메일 SDK에 종속되지 않는다.
 *
 * <p>책임: 결제, 환불, 포인트 원장, 결제사 이벤트.
 *
 * <p>ERD v1.16 설계 영역: 장바구니·주문·결제(03) 중 결제·환불·포인트 + 공통 기록(06)의 결제사 이벤트.
 *
 * <p>소유 테이블: payments, refunds, refund_items, point_accounts, point_entries, provider_events
 */
package com.subart.payment.domain;
