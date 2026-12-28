/**
 * domain 계층 — 엔터티·VO, 업무 규칙·불변 조건·상태 전이.
 *
 * <p>HTTP 요청 객체, ORM 저장 세부, OAuth·PG·메일 SDK에 종속되지 않는다.
 *
 * <p>책임: 장르 기준 정보, 아티스트, 릴리스와 수록곡, 트랙·크레딧·트랙 가격, 음원 버전·재생본·권리 확인,
 * 재생 자격과 재생 허가.
 *
 * <p>ERD v1.17 설계 영역: 음악(09).
 *
 * <p>소유 테이블: music_genre, music_artist, music_artist_genre, music_release, music_release_track,
 * music_track, music_track_credit, music_track_price_version, music_audio_version,
 * music_audio_rendition, music_rights_declaration, music_playback_eligibility, music_playback_grant
 *
 * <p>DB 트리거: music_track_price_version은 행을 더할 수만 있다. UPDATE와 DELETE는 트리거
 * tr_music_track_price_version_immutable이 거부한다(V20261228_1). 가격을 바꿀 때는 새 버전을 더한다.
 * 테스트 데이터는 트랜잭션을 되돌려 지운다. 테스트용 DB에서 트랙을 비울 때는 TRUNCATE music_track CASCADE를 쓴다.
 */
package com.subart.content.music.domain;
