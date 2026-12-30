/**
 * OAuth 인증 인프라 — 구글·카카오·네이버 제공자 프로토콜 검증, 외부 계정과 내부 회원의 연결 기록.
 *
 * <p>별도 서비스로 분리하지 않고 user-service 안에 둔다. 가입 시 회원과 외부 계정 연결을 한 트랜잭션으로
 * 저장하고, 로그인 직후 회원 상태(ACTIVE)와 역할을 확인해야 하기 때문이다. 회원 상태·역할 규칙은 domain에
 * 남기고, 로그인 유스케이스는 application이 이 어댑터와 계정 도메인을 조율한다(POL-19).
 *
 * <p>ERD v1.16 설계 영역: OAuth 인증 인프라(08).
 *
 * <p>추가 예정 테이블: oauth_account
 */
package com.subart.user.infrastructure.oauth;
