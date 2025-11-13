package com.aipia.assignment.order.controller.dto;

import com.aipia.assignment.order.domain.Order;
import com.aipia.assignment.order.domain.enums.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        Long memberId,
        long totalAmount,
        OrderStatus status,
        List<OrderItemResponse> items
) {

    public static OrderResponse of(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(OrderItemResponse::of)
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getMember().getId(),
                order.getTotalAmount(),
                order.getStatus(),
                itemResponses
        );
    }
}