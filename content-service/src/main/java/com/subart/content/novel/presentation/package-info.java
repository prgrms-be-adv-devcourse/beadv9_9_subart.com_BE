/**
 * presentation 계층 — HTTP 요청·응답과 DTO 변환, 입력 형식 검증, 인증 주체 전달, 유스케이스 호출과 오류 표현.
 * 다른 서비스가 Kafka로 보낸 이벤트를 받는 리스너는 event 패키지에 둔다.
 *
 * <p>업무 판정이나 저장소 변경을 직접 수행하지 않는다.
 */
package com.subart.content.novel.presentation;
