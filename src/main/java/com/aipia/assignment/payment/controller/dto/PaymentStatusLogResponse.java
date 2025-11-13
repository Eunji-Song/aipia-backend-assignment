package com.aipia.assignment.payment.controller.dto;

import com.aipia.assignment.payment.domain.PaymentStatusLog;
import com.aipia.assignment.payment.domain.enums.PaymentStatus;

import java.time.LocalDateTime;

public record PaymentStatusLogResponse(
        PaymentStatus previousStatus,
        PaymentStatus newStatus,
        String reason,
        String changedBy,
        LocalDateTime occurredAt
) {
    public static PaymentStatusLogResponse of(PaymentStatusLog log) {
        return new PaymentStatusLogResponse(
                log.getPreviousStatus(),
                log.getNewStatus(),
                log.getReason(),
                log.getChangedBy(),
                log.getOccurredAt()
        );
    }
}