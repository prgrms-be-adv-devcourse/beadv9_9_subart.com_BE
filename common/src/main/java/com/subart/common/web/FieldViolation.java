package com.subart.common.web;

// 입력값 오류 하나. 응답의 errors 배열에 들어간다.
public record FieldViolation(
        String field,       // 잘못된 필드나 파라미터의 이름
        String message      // 무엇이 잘못됐는지
) {
}
