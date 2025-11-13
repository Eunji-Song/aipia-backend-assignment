package com.aipia.assignment.payment.repository;

import com.aipia.assignment.payment.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // 멱등키 중복 체크용
    boolean existsByPaymentKey(String paymentKey);

    // 결제 내역 조회
    Optional<Payment> findByIdAndOrderMemberId(Long paymentId, Long memberId);

    // order 하위 결제 로그 조회
    List<Payment> findAllByOrderIdOrderByCreatedAtDesc(Long orderId);

}
