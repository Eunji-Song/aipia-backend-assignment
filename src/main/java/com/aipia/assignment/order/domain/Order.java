package com.aipia.assignment.order.domain;

import com.aipia.assignment.common.entity.BaseEntity;
import com.aipia.assignment.member.domain.Member;
import com.aipia.assignment.order.domain.enums.OrderStatus;
import com.aipia.assignment.payment.domain.PaymentStatusLog;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders",
        indexes = {@Index(name = "idx_orders_member_id", columnList = "member_id")})
@SQLDelete(sql = "UPDATE orders SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Order extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(nullable = false)
    private Long totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private OrderStatus status = OrderStatus.CREATED;

    @Version
    private Long version; // 낙관적 락

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST, orphanRemoval = false)
    @Builder.Default
    private List<OrderStatusLog> statusLogs = new ArrayList<>();

    public void updateStatus(OrderStatus newStatus, String changedBy, String reason) {
        OrderStatus previous = this.status;
        this.status = newStatus;

        // 상태 로그 생성
        OrderStatusLog log = OrderStatusLog.of(
                this,
                previous,
                newStatus,
                changedBy,
                reason
        );

        this.statusLogs.add(log);
    }
}