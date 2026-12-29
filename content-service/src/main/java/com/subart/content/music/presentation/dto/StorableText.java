package com.subart.content.music.presentation.dto;

import com.subart.content.common.domain.ControlCharacters;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// 저장해도 되는 문자열이어야 한다. 줄바꿈과 탭이 아닌 제어 문자가 들어 있으면 받지 않는다. null은 통과한다.
// 몰래 지우면 보낸 값과 저장된 값이 달라지므로 거절한다. 기준은 domain의 ControlCharacters다.
// 그 가운데 NUL(U+0000)은 PostgreSQL이 담지 못해서, 조회 조건으로 넘기기만 해도 DB 오류(500)가 난다.
// 활동명 중복과 장르 확인처럼 domain보다 먼저 DB를 읽는 곳이 있으므로 요청에서 막는다.
@Pattern(regexp = ControlCharacters.FREE_FORMAT)
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@interface StorableText {

    String message() default "줄바꿈과 탭이 아닌 제어 문자를 쓸 수 없습니다";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
