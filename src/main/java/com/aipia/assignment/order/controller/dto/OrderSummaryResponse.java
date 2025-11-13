package com.aipia.assignment.order.controller.dto;

import com.aipia.assignment.order.domain.enums.OrderStatus;

import java.time.LocalDateTime;

public record OrderSummaryResponse(
        Long id,
        long totalAmount,
        OrderStatus status,
        LocalDateTime createdAt
) {}