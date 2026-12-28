package com.subart.order.domain.cart;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

// 장바구니 저장소. 구현은 infrastructure의 어댑터가 한다.
public interface CartItemRepository {

    // 최근에 담은 순서로 돌려준다.
    List<CartItem> findByMember(UUID memberId);

    // 바로 DB에 반영한다. 이미 담은 회차면 CART_ITEM_DUPLICATED를 던진다.
    CartItem save(CartItem item);

    // 담겨 있지 않으면 아무 일도 하지 않는다.
    void delete(UUID memberId, Collection<UUID> unitIds);
}
