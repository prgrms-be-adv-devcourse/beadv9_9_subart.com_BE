package com.subart.settlement.domain;

// 지급 원장 저장소. 원장은 추가만 한다. 구현은 infrastructure에 있다(PayoutEntryRepositoryAdapter)
public interface PayoutEntryRepository {

    // 저장하고 바로 DB에 보낸다. 같은 지급 요청의 원장이 이미 있으면 유니크 제약(payout_request_id)에 걸린다
    PayoutEntry save(PayoutEntry payoutEntry);
}
