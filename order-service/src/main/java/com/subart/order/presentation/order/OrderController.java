package com.subart.order.presentation.order;

import com.subart.order.application.order.OrderRefundService;
import com.subart.order.application.order.OrderResult;
import com.subart.order.application.order.OrderService;
import com.subart.order.presentation.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

// 주문 API. 명세는 docs/order/api.md에 있다.
@RestController
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderRefundService orderRefundService;

    @GetMapping("/orders/{orderId}")
    public OrderResponse get(@RequestHeader Long memberId, @PathVariable Long orderId) {
        return OrderResponse.from(orderService.get(memberId, orderId));
    }

    // page의 상한은 page × size가 int 범위를 넘어 500이 나는 것을 막는다. 크기 자체에 다른 뜻은 없다.
    @GetMapping("/orders")
    public PageResponse<OrderResponse> getHistory(@RequestHeader Long memberId,
                                                  @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
                                                  @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.from(orderService.getHistory(memberId, page, size).map(OrderResponse::from));
    }

    // 새로 만들면 201, 같은 결제 대기 주문이 이미 있으면 200이다.
    @PostMapping("/orders")
    public ResponseEntity<OrderResponse> create(@RequestHeader Long memberId, @Valid @RequestBody CreateOrderRequest request) {
        OrderResult result = orderService.create(memberId, request.unitIds());
        OrderResponse body = OrderResponse.from(result.order());
        return result.created()
                ? ResponseEntity.created(URI.create("/orders/" + body.orderId())).body(body)
                : ResponseEntity.ok(body);
    }

    // 200은 요청을 처리했다는 뜻이다. 환불됐는지는 항목마다 status로 알린다.
    @PostMapping("/orders/{orderId}/refunds")
    public RefundResponse refund(@RequestHeader Long memberId, @PathVariable Long orderId, @Valid @RequestBody RefundRequest request) {
        return RefundResponse.from(orderRefundService.request(memberId, orderId, request.orderItemIds()));
    }
}
