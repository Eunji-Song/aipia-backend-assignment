package com.aipia.assignment.order.domain;

import com.aipia.assignment.common.entity.BaseEntity;
import com.aipia.assignment.order.domain.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "order_status_logs",
        indexes = {
                @Index(name = "idx_order_status_logs_order_id", columnList = "order_id"),
                @Index(name = "idx_order_status_logs_status", columnList = "new_status"),
                @Index(name = "idx_order_status_logs_occurred_at", columnList = "occurred_at")
        })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class OrderStatusLog extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 20)
    private OrderStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 20)
    private OrderStatus newStatus;

    @Column(length = 255)
    private String reason;

    @Column(length = 100)
    private String changedBy;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    public static OrderStatusLog of(Order order,
                                    OrderStatus previousStatus,
                                    OrderStatus newStatus,
                                    String changedBy,
                                    String reason) {
        return OrderStatusLog.builder()
                .order(order)
                .previousStatus(previousStatus)
                .newStatus(newStatus)
                .changedBy(changedBy)
                .reason(reason)
                .occurredAt(LocalDateTime.now())
                .build();
    }
}