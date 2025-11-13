package com.aipia.assignment.payment.controller.dto;

import com.aipia.assignment.payment.domain.enums.PaymentMethod;

public record PaymentRequest(
        Long memberId,
        Long orderId,
        long amount,
        PaymentMethod method,
        String paymentKey
) {}