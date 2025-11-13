package com.aipia.assignment.order.repository;

import com.aipia.assignment.order.domain.OrderStatusLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderStatusLogRepository extends JpaRepository<OrderStatusLog, Long> {
}
