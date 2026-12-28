package com.subart.settlement.application;

// 배분 생성의 결과. 같은 요청이 다시 오면 새로 만들지 않고 이미 있는 배분을 돌려주므로,
// 이번에 만든 것인지(created)를 함께 알려 준다. 컨트롤러가 이 값으로 201과 200을 고른다
public record AllocationCreation(AllocationInfo allocation, boolean created) {
}
