package com.aipia.assignment.order.service;

import com.aipia.assignment.common.exception.BadRequestException;
import com.aipia.assignment.common.exception.ErrorCode;
import com.aipia.assignment.common.exception.NotFoundException;
import com.aipia.assignment.member.domain.Member;
import com.aipia.assignment.member.repository.MemberRepository;
import com.aipia.assignment.order.controller.dto.OrderCreateRequest;
import com.aipia.assignment.order.controller.dto.OrderItemResponse;
import com.aipia.assignment.order.controller.dto.OrderResponse;
import com.aipia.assignment.order.controller.dto.OrderSummaryResponse;
import com.aipia.assignment.order.domain.Order;
import com.aipia.assignment.order.domain.OrderItem;
import com.aipia.assignment.order.domain.OrderStatusLog;
import com.aipia.assignment.order.domain.enums.OrderStatus;
import com.aipia.assignment.order.repository.OrderRepository;
import com.aipia.assignment.order.repository.OrderStatusLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class OrderService {

    private final MemberRepository memberRepository;
    private final OrderRepository orderRepository;
    private final OrderStatusLogRepository orderStatusLogRepository;

    /**
     * 주문 생성
     */
    @Transactional
    public OrderResponse createOrder(OrderCreateRequest req) {
        // 아이템 검증
        if (req.items() == null || req.items().isEmpty()) {
            throw new BadRequestException(ErrorCode.INVALID_INPUT);
        }

        req.items().forEach(item -> {
            if (item.unitPrice() <= 0 || item.quantity() <= 0) {
                throw new BadRequestException(ErrorCode.INVALID_INPUT);
            }
        });

        // 회원 조회
        Member member = getMember(req.memberId());

        // 주문 금액 계산
        long totalAmount = req.items().stream()
                .mapToLong(i -> i.unitPrice() * i.quantity())
                .sum();

        // 주문 생성
        Order order = Order.builder()
                .member(member)
                .totalAmount(totalAmount)
                .status(OrderStatus.CREATED)
                .build();

        // 아이템 생성
        List<OrderItem> orderItems = req.items().stream()
                .map(item -> OrderItem.builder()
                        .order(order)
                        .itemName(item.itemName())
                        .unitPrice(item.unitPrice())
                        .quantity(item.quantity())
                        .build()
                )
                .toList();

        order.getItems().addAll(orderItems);

        // 주문 저장
        Order savedOrder = orderRepository.save(order);

        // 로그 저장
        OrderStatusLog log = OrderStatusLog.of(
                savedOrder,
                null,
                OrderStatus.CREATED,
                "SYSTEM",
                "주문 생성"
        );
        orderStatusLogRepository.save(log);

        return OrderResponse.of(savedOrder);
    }

    /**
     * 주문 목록 조회
     */
    public List<OrderSummaryResponse> getMemberOrders(Long memberId) {

        Member member = getMember(memberId);

        List<Order> orders =
                orderRepository.findAllByMemberIdOrderByCreatedAtDesc(member.getId());

        return orders.stream()
                .map(o -> new OrderSummaryResponse(
                        o.getId(),
                        o.getTotalAmount(),
                        o.getStatus(),
                        o.getCreatedAt()
                ))
                .toList();
    }

    /**
     * 주문 단건 조회
     */
    public OrderResponse getOrder(Long orderId, Long memberId) {
        Order order = orderRepository.findByIdAndMemberId(orderId, memberId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.ORDER_NOT_FOUND));

        return OrderResponse.of(order);
    }

    /**
     * 회원 조회
     */
    private Member getMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.MEMBER_NOT_FOUND));
    }
}