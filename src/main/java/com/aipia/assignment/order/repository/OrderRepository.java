package com.aipia.assignment.order.repository;

import com.aipia.assignment.order.domain.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    // 회원의 주문 목록을 최신순으로 조회
    List<Order> findAllByMemberIdOrderByCreatedAtDesc(Long memberId);

    // 주문 단건 조회
    Optional<Order> findByIdAndMemberId(Long id, Long memberId);
}
