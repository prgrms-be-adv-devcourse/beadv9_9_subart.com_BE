package com.subart.settlement.application;

// 지급사가 돌려준 이체 결과. 성공일 때만 지급사 이체 ID가 있다
public record PayoutResult(Status status, String providerTransferId) {

    public enum Status {
        SUCCEEDED,  // 이체됐다
        FAILED,     // 이체되지 않았다. 다시 보내도 된다
        UNKNOWN     // 응답이 없어 결과를 모른다. 다시 보내지 않고 결과를 조회한다
    }

    public static PayoutResult succeeded(String providerTransferId) {
        return new PayoutResult(Status.SUCCEEDED, providerTransferId);
    }

    public static PayoutResult failed() {
        return new PayoutResult(Status.FAILED, null);
    }

    public static PayoutResult unknown() {
        return new PayoutResult(Status.UNKNOWN, null);
    }
}
