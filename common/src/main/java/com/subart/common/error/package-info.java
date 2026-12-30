/**
 * 공통 오류 코드와 업무 예외.
 *
 * <p>Spring과 HTTP에 묶이지 않는 순수 Java다. 서비스의 domain·application 계층이 여기 있는 예외를 던지고,
 * HTTP 응답으로 바꾸는 일은 {@code com.subart.common.web}이 맡는다.
 *
 * <p>서비스는 {@link com.subart.common.error.ErrorCode}를 enum으로 구현해 자기 오류 코드를 정한다.
 *
 * <p>메시지를 받아 처리하다 난 오류는 {@link com.subart.common.error.MessageFailureKind}로 구분한다.
 * 오류 코드는 기본으로 {@code REJECTED}이다. 중복을 뜻하는 코드는 {@code DUPLICATE}로,
 * 먼저 올 요청을 기다리면 되는 코드는 {@code RETRY}로 재정의한다.
 * {@link com.subart.common.error.BusinessException}이 아닌 예외는 일시적 실패로 보고 다시 시도한다.
 */
package com.subart.common.error;
