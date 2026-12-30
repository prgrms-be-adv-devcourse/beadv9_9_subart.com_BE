/**
 * infrastructure 계층 — 저장소 구현, 외부 연동 어댑터, 네트워크·DB 접근, 워커 실행 기술.
 *
 * <p>application·domain이 정의한 인터페이스를 구현한다. 업무 정책을 독자적으로 결정하지 않는다.
 *
 * <p>OAuth 인증 인프라(제공자 어댑터, oauth_accounts)는 하위 패키지 {@code oauth}에 둔다.
 *
 * <p>user와 creator의 저장소 구현을 구분하고 인증 연동은 oauth에 둔다.
 */
package com.subart.user.infrastructure;
