/**
 * domain 계층 — 엔터티·VO, 업무 규칙·불변 조건·상태 전이.
 *
 * <p>HTTP 요청 객체, ORM 저장 세부, OAuth·PG·메일 SDK에 종속되지 않는다.
 *
 * <p>책임: 시리즈·시즌·회차·버전, 피드백·리뷰, 게시 상태, 콘텐츠 신고와 조치.
 *
 * <p>ERD v1.16 설계 영역: 콘텐츠(02).
 *
 * <p>소유 테이블: series, seasons, units, unit_versions, unit_assets, feedback, comment_likes, reviews,
 * banner_placements, content_reports, content_report_actions, rental_entitlement
 */
package com.subart.content.novel.domain;
