package com.subart.settlement.application;

import java.util.List;

// 보류 요청의 결과. 이번 요청이 보류를 새롭게 하나라도 걸었으면 created가 true, 이미 다 걸려 있었으면 false다
public record RefundHoldCreation(List<RefundHoldInfo> holds, boolean created) {
}
