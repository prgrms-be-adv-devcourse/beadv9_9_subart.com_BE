package com.subart.order.presentation.cart;

import com.subart.order.application.cart.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

// 장바구니 API. 명세는 docs/order/api.md에 있다.
@RestController
@RequestMapping("/me/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public List<CartItemResponse> getItems(@RequestHeader UUID memberId) {
        return cartService.getItems(memberId).stream().map(CartItemResponse::from).toList();
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public CartItemResponse add(@RequestHeader UUID memberId, @Valid @RequestBody AddCartItemRequest request) {
        return CartItemResponse.from(cartService.add(memberId, request.unitId()));
    }

    @DeleteMapping("/items/{unitId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@RequestHeader UUID memberId, @PathVariable UUID unitId) {
        cartService.remove(memberId, unitId);
    }
}
