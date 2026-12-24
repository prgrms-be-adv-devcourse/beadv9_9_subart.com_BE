/**
 * 공통 오류 코드와 업무 예외.
 *
 * <p>Spring과 HTTP에 묶이지 않는 순수 Java다. 서비스의 domain·application 계층이 여기 있는 예외를 던지고,
 * HTTP 응답으로 바꾸는 일은 {@code com.subart.common.web}이 맡는다.
 *
 * <p>서비스는 {@link com.subart.common.error.ErrorCode}를 enum으로 구현해 자기 오류 코드를 정한다.
 */
package com.subart.common.error;
