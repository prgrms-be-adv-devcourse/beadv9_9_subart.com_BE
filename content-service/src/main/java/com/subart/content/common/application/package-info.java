/**
 * application 계층 — 도메인(music, novel)이 함께 쓰는 확인 절차, 외부 연동의 포트, 요청 번호.
 *
 * <p>content-service 안에서만 같은 뜻으로 쓰는 것을 둔다. 모든 서비스가 같은 뜻으로 쓰는 것은 루트의 common 모듈에,
 * 한 도메인만 쓰는 것은 그 도메인의 패키지에 둔다.
 */
package com.subart.content.common.application;
