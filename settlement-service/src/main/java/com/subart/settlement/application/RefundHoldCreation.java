package com.subart.settlement.application;

// 보류 요청의 결과. 이번 요청이 보류를 새롭게 걸었으면 created가 true, 이미 걸려 있었으면 false다
public record RefundHoldCreation(RefundHoldInfo hold, boolean created) {
}
