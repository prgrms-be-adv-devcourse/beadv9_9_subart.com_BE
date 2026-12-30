package com.subart.order.application.cart;

import com.subart.order.domain.cart.CartItem;
import com.subart.order.domain.cart.CartItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 장바구니 조회, 담기, 빼기.
// 회차가 있는지, 파는지, 이미 대여 중인지는 여기서 보지 않는다. 주문할 때 확인하고 거절한다.
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemRepository cartItems;

    @Transactional(readOnly = true)
    public List<CartItem> getItems(Long memberId) {
        return cartItems.findByMember(memberId);
    }

    @Transactional
    public CartItem add(Long memberId, Long unitId) {
        return cartItems.save(CartItem.create(memberId, unitId));
    }

    @Transactional
    public void remove(Long memberId, Long unitId) {
        cartItems.delete(memberId, List.of(unitId));
    }
}
