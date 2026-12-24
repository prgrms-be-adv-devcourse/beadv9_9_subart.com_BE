/**
 * 공통 오류 응답. 예외를 RFC 9457 Problem Details 본문으로 바꾼다.
 *
 * <p>Spring MVC를 쓰는 서비스가 {@code implementation project(':common')}을 넣으면
 * {@link com.subart.common.web.CommonWebAutoConfiguration}이 핸들러를 자동으로 등록한다.
 * 게이트웨이처럼 WebFlux로 도는 모듈에서는 등록되지 않는다.
 *
 * <p>{@code @WebMvcTest} 같은 슬라이스 테스트는 자동 설정을 일부만 읽는다. 오류 응답까지 확인하려면
 * 테스트에 {@code @ImportAutoConfiguration(CommonWebAutoConfiguration.class)}를 붙인다.
 */
package com.subart.common.web;
