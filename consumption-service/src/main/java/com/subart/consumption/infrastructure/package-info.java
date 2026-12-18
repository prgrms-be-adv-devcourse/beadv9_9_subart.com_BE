/**
 * infrastructure 계층 — 저장소 구현, 외부 연동 어댑터, 네트워크·DB 접근, 워커 실행 기술.
 *
 * <p>application·domain이 정의한 인터페이스를 구현한다. 업무 정책을 독자적으로 결정하지 않는다.
 *
 * <p>예: 이어보기 캐시(Redis {@code resume:{userId}:{seriesId}}, POL-26). 위치 원본은 PostgreSQL에 둔다.
 */
package com.subart.consumption.infrastructure;
