package com.aipia.assignment.payment.controller.dto;

import com.aipia.assignment.payment.domain.Payment;
import com.aipia.assignment.payment.domain.enums.PaymentMethod;
import com.aipia.assignment.payment.domain.enums.PaymentStatus;

import java.util.List;

public record PaymentResponse(
        Long id,
        Long orderId,
        Long amount,
        PaymentMethod method,
        PaymentStatus status,
        String paymentKey,
        List<PaymentStatusLogResponse> logs
) {
    public static PaymentResponse of(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getOrder().getId(),
                payment.getAmount(),
                payment.getMethod(),
                payment.getStatus(),
                payment.getPaymentKey(),
                payment.getStatusLogs().stream()
                        .map(PaymentStatusLogResponse::of)
                        .toList()
        );
    }
}