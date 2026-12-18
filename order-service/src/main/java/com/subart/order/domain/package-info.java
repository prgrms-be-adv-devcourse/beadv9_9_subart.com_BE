/**
 * domain 계층 — 엔터티·VO, 업무 규칙·불변 조건·상태 전이.
 *
 * <p>HTTP 요청 객체, ORM 저장 세부, OAuth·PG·메일 SDK에 종속되지 않는다.
 *
 * <p>책임: 장바구니, 주문과 주문 항목 스냅샷, 대여 조건, 회차 이용권.
 *
 * <p>ERD v1.16 설계 영역: 장바구니·주문·결제(03) 중 장바구니·주문·이용권.
 *
 * <p>소유 테이블: carts, cart_items, orders, order_items, rental_term_versions, rental_entitlements
 */
package com.subart.order.domain;
