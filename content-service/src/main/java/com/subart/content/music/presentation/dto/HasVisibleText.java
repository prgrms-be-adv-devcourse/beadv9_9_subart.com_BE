package com.subart.content.music.presentation.dto;

import com.subart.content.common.domain.VisibleCharacters;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// 화면에 보이는 글자가 하나 이상 있어야 한다. null은 통과하므로 필수 항목에는 @NotNull을 함께 붙인다.
// @NotBlank는 폭 없는 공백(U+200B)이나 한글 채움 문자(U+3164)만으로 된 값을 받는다. 기준은 domain의 VisibleCharacters다.
@Constraint(validatedBy = HasVisibleText.Validator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@interface HasVisibleText {

    String message() default "보이는 글자가 하나 이상 있어야 합니다";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<HasVisibleText, String> {

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            return value == null || VisibleCharacters.existIn(value);
        }
    }
}
