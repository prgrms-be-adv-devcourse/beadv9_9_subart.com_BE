package com.subart.order.presentation.order;

import com.subart.order.application.order.OrderResult;
import com.subart.order.application.order.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

// 주문 API. 명세는 docs/order/api.md에 있다.
@RestController
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @GetMapping("/orders/{orderId}")
    public OrderResponse get(@RequestHeader UUID memberId, @PathVariable UUID orderId) {
        return OrderResponse.from(orderService.get(memberId, orderId));
    }

    // 새로 만들면 201, 같은 결제 대기 주문이 이미 있으면 200이다.
    @PostMapping("/orders")
    public ResponseEntity<OrderResponse> create(@RequestHeader UUID memberId, @Valid @RequestBody CreateOrderRequest request) {
        OrderResult result = orderService.create(memberId, request.unitIds());
        OrderResponse body = OrderResponse.from(result);
        return result.created()
                ? ResponseEntity.created(URI.create("/orders/" + body.orderId())).body(body)
                : ResponseEntity.ok(body);
    }
}
