package com.aipia.assignment.payment.domain;

import com.aipia.assignment.common.entity.BaseEntity;
import com.aipia.assignment.payment.domain.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "payment_status_logs",
        indexes = {
                @Index(name = "idx_payment_status_logs_payment_id", columnList = "payment_id"),
                @Index(name = "idx_payment_status_logs_status", columnList = "status"),
                @Index(name = "idx_payment_status_logs_occurred_at", columnList = "occurred_at")
        })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class PaymentStatusLog extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PaymentStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus newStatus;

    @Column(length = 255)
    private String reason;

    @Column(length = 100)
    private String changedBy; // SYSTEM | USER:<id> | ADMIN:<id>

    @Column(nullable = false)
    private LocalDateTime occurredAt;

    public static PaymentStatusLog of(Payment p, PaymentStatus prev, PaymentStatus now, String by, String reason) {
        return PaymentStatusLog.builder()
                .payment(p)
                .previousStatus(prev)
                .newStatus(now)
                .changedBy(by)
                .reason(reason)
                .occurredAt(LocalDateTime.now())
                .build();
    }

    public void setPayment(Payment payment) {
        this.payment = payment;
    }
}