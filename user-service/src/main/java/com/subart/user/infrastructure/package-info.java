/**
 * infrastructure 계층 — 저장소 구현, 외부 연동 어댑터, 네트워크·DB 접근, 워커 실행 기술.
 *
 * <p>application·domain이 정의한 인터페이스를 구현한다. 업무 정책을 독자적으로 결정하지 않는다.
 *
 * <p>OAuth 인증 인프라(제공자 어댑터, oauth_accounts)는 하위 패키지 {@code oauth}에 둔다.
 * 로그인 세션 저장소(Redis {@code auth:session:{sid}}, POL-25)도 이 계층이 구현한다.
 */
package com.subart.user.infrastructure;
