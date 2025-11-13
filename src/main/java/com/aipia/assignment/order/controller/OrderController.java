package com.aipia.assignment.order.controller;

import com.aipia.assignment.common.exception.ApiResponse;
import com.aipia.assignment.order.controller.dto.OrderCreateRequest;
import com.aipia.assignment.order.controller.dto.OrderResponse;
import com.aipia.assignment.order.controller.dto.OrderSummaryResponse;
import com.aipia.assignment.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @RequestBody @Valid OrderCreateRequest req
    ) {
        OrderResponse response = orderService.createOrder(req);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderSummaryResponse>>> getMemberOrders(
            @RequestParam("memberId") Long memberId
    ) {
        List<OrderSummaryResponse> responses = orderService.getMemberOrders(memberId);
        return ResponseEntity.ok(ApiResponse.success(responses));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(
            @PathVariable Long orderId,
            @RequestParam Long memberId
    ) {
        OrderResponse response = orderService.getOrder(orderId, memberId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}