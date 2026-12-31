/**
 * 금액의 자릿수와 자릿수 규칙, 여러 서비스가 함께 쓰는 도메인별 가격 한도.
 *
 * <p>금액은 {@code BigDecimal}, 컬럼은 {@code numeric(19,2)}로 모든 서비스가 맞춘다.
 * Spring과 JPA에 묶이지 않는 순수 Java다.
 *
 * <p>금액 값 객체, 통화, 반올림 방식은 여기 두지 않는다. 각 서비스의 domain 계층이 정한다.
 */
package com.subart.common.money;
