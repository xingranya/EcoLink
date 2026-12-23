package com.sakuramall.server.controller;

import com.sakuramall.server.common.ApiResponse;
import com.sakuramall.server.dto.order.CreateOrderRequest;
import com.sakuramall.server.dto.order.DigitalCodeResponse;
import com.sakuramall.server.dto.order.OrderResponse;
import com.sakuramall.server.service.OrderService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ApiResponse<OrderResponse> create(@RequestBody CreateOrderRequest request) {
        return ApiResponse.ok(orderService.createOrder(request));
    }

    @GetMapping
    public ApiResponse<List<OrderResponse>> list(@RequestParam(required = false) String status) {
        return ApiResponse.ok(orderService.list(status));
    }

    @GetMapping("/digital-codes")
    public ApiResponse<List<DigitalCodeResponse>> digitalCodes() {
        return ApiResponse.ok(orderService.listMyDigitalCodes());
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(orderService.detail(id));
    }

    @PostMapping("/{id}/pay")
    public ApiResponse<OrderResponse> pay(@PathVariable Long id,
                                          @RequestBody(required = false) Map<String, String> body) {
        String payMethod = body != null ? body.get("payMethod") : null;
        return ApiResponse.ok(orderService.pay(id, payMethod));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<OrderResponse> cancel(@PathVariable Long id) {
        return ApiResponse.ok(orderService.cancel(id));
    }

    @PostMapping("/{id}/confirm")
    public ApiResponse<OrderResponse> confirm(@PathVariable Long id) {
        return ApiResponse.ok(orderService.confirmReceipt(id));
    }
}
