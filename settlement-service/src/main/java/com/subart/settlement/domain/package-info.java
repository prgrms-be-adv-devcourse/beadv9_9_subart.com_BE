/**
 * domain 계층 — 엔터티·VO, 업무 규칙·불변 조건·상태 전이.
 *
 * <p>HTTP 요청 객체, ORM 저장 세부, OAuth·PG·메일 SDK에 종속되지 않는다.
 *
 * <p>책임: 건별 배분, 월 정산, 지급·조정·보류, 광고 수익.
 *
 * <p>ERD v1.16 설계 영역: 배분과 지급(05).
 *
 * <p>소유 테이블: allocations, adjustments, payout_entries, payout_holds, payout_requests, ad_revenues,
 * monthly_settlements, monthly_settlement_items
 */
package com.subart.settlement.domain;
