package com.aipia.assignment.order.controller.dto;

import com.aipia.assignment.order.domain.OrderItem;

public record OrderItemResponse(
        String itemName,
        long unitPrice,
        int quantity
) {
    public static OrderItemResponse of(OrderItem item) {
        return new OrderItemResponse(
                item.getItemName(),
                item.getUnitPrice(),
                item.getQuantity()
        );
    }
}