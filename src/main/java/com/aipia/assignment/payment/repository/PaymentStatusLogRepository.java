package com.aipia.assignment.payment.repository;

import com.aipia.assignment.payment.domain.PaymentStatusLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentStatusLogRepository extends JpaRepository<PaymentStatusLog, Long> {
}
