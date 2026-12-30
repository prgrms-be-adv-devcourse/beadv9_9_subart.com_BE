/**
 * domain 계층 — 엔터티·VO, 업무 규칙·불변 조건·상태 전이.
 *
 * <p>HTTP 요청 객체, ORM 저장 세부, OAuth·PG·메일 SDK에 종속되지 않는다.
 *
 * <p>책임: 시리즈·시즌·회차·버전, 열람 자격, 찜, 댓글·리뷰, 배너, 게시 상태, 변경 이력, 콘텐츠 신고와 조치.
 *
 * <p>ERD v1.19 설계 영역: 소설(10). 테이블은 {@code novel/novel-erd.dbml}, 계획은 {@code src/main/resources/docs/novel}에서
 * 번호가 가장 큰 PLAN 파일에 있다.
 *
 * <p>소유 테이블: novel_genre, novel_tag, novel_series, novel_series_tag, novel_season, novel_unit,
 * novel_unit_version, novel_reading_eligibility, novel_series_stat, novel_series_favorite, novel_comment,
 * novel_comment_like, novel_series_review, novel_banner_placement, novel_change_history, content_report,
 * content_report_action
 */
package com.subart.content.novel.domain;
