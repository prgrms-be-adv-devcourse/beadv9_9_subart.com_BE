package com.subart.content.music.presentation.dto;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// DB에 저장할 수 있는 문자열이어야 한다. NUL 문자(U+0000)가 들어 있으면 받지 않는다. null은 통과한다.
// PostgreSQL의 문자열은 NUL을 담지 못해서, 저장할 때는 물론 조회 조건으로 넘기기만 해도 DB 오류(500)가 난다.
// 활동명 중복과 장르 확인처럼 domain보다 먼저 DB를 읽는 곳이 있으므로 요청에서 막는다.
@Pattern(regexp = "[^\\x00]*")
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@interface StorableText {

    String message() default "NUL 문자를 쓸 수 없습니다";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
