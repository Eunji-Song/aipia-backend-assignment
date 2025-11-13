package com.aipia.assignment.payment.domain;

import com.aipia.assignment.common.entity.BaseEntity;
import com.aipia.assignment.order.domain.Order;
import com.aipia.assignment.payment.domain.enums.PaymentMethod;
import com.aipia.assignment.payment.domain.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "payments",
        indexes = {@Index(name = "idx_payments_order_id", columnList = "order_id")})
@SQLDelete(sql = "UPDATE payments SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Payment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(nullable = false)
    private Long amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.REQUESTED;

    @Column(nullable = false, unique = true, length = 255)
    private String paymentKey; // 멱등/식별 키

    @OneToMany(mappedBy = "payment", cascade = CascadeType.PERSIST, orphanRemoval = false)
    @Builder.Default
    private List<PaymentStatusLog> statusLogs = new ArrayList<>();


    public void addStatusLog(PaymentStatusLog log) {
        this.statusLogs.add(log);
        log.setPayment(this);
    }

    // 결제 상태 변경 + 상태 로그 기록을 한 번에 처리
    public void changeStatus(PaymentStatus newStatus, String by, String reason) {
        PaymentStatus prev = this.status;
        this.status = newStatus;

        addStatusLog(PaymentStatusLog.of(this, prev, newStatus, by, reason));
    }


    // 결제 요청
    public void request(String by, String reason) {
        changeStatus(PaymentStatus.REQUESTED, by, reason);
    }

    // 결제 성공 처리
    public void succeed(String by, String reason) {
        changeStatus(PaymentStatus.SUCCEEDED, by, reason);
    }

    // 결제 실패 처리
    public void fail(String by, String reason) {
        changeStatus(PaymentStatus.FAILED, by, reason);
    }

    // 결제 취소 처리
    public void cancel(String by, String reason) {
        changeStatus(PaymentStatus.CANCELED, by, reason);
    }

}