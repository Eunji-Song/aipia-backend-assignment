package com.aipia.assignment.payment.service;

import com.aipia.assignment.common.exception.BadRequestException;
import com.aipia.assignment.common.exception.ConflictException;
import com.aipia.assignment.common.exception.ErrorCode;
import com.aipia.assignment.common.exception.NotFoundException;
import com.aipia.assignment.member.repository.MemberRepository;
import com.aipia.assignment.order.domain.Order;
import com.aipia.assignment.order.domain.enums.OrderStatus;
import com.aipia.assignment.order.repository.OrderRepository;
import com.aipia.assignment.order.repository.OrderStatusLogRepository;
import com.aipia.assignment.payment.controller.dto.PaymentRequest;
import com.aipia.assignment.payment.controller.dto.PaymentResponse;
import com.aipia.assignment.payment.domain.Payment;
import com.aipia.assignment.payment.domain.enums.PaymentStatus;
import com.aipia.assignment.payment.repository.PaymentRepository;
import com.aipia.assignment.payment.repository.PaymentStatusLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PaymentService {

    private final MemberRepository memberRepository;
    private final OrderRepository orderRepository;
    private final OrderStatusLogRepository orderStatusLogRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentStatusLogRepository paymentStatusLogRepository;

    /**
     * 결제 요청
     */
    @Transactional
    public PaymentResponse pay(PaymentRequest request) {

        // 주문 내역 조회
        Order order = orderRepository.findByIdAndMemberId(request.orderId(), request.memberId())
                .orElseThrow(() -> new NotFoundException(ErrorCode.ORDER_NOT_FOUND));

        // 멱등키 중복
        if (paymentRepository.existsByPaymentKey(request.paymentKey())) {
            throw new BadRequestException(ErrorCode.PAYMENT_DUPLICATE_KEY);
        }

        // 이미 결제된 주문은 재결제 불가
        if (order.getStatus() == OrderStatus.PAID) {
            throw new ConflictException(ErrorCode.CONFLICT);
        }

        // 결제 금액 - 주문 금액 불일치
        if (request.amount() != order.getTotalAmount()) {
            throw new BadRequestException(ErrorCode.PAYMENT_AMOUNT_MISMATCH);
        }


        // 엔티티 생성
        Payment payment = Payment.builder()
                .order(order)
                .amount(request.amount())
                .method(request.method())
                .paymentKey(request.paymentKey())
                .status(PaymentStatus.REQUESTED)
                .build();

        // 요청 상태 업데이트 + 로그 생성
        payment.request("SYSTEM", "결제 요청 생성");

        // 결제 데이터 생성
        Payment savedPayment = paymentRepository.save(payment);

        // 결제 완료 상태 업데이트 + 로그 생성
        savedPayment.succeed("SYSTEM", "결제 승인 완료");

        // 결제 로그 전체 데이터 저장
        paymentStatusLogRepository.saveAll(savedPayment.getStatusLogs());

        // 주문 상태 변경 + 로그 생성
        order.updateStatus(OrderStatus.PAID, "SYSTEM", "결제 성공");

        return PaymentResponse.of(savedPayment);
    }

    /**
     * 결제 단건 조회
     */
    public PaymentResponse getPayment(Long memberId, Long paymentId) {
        // 결제 내역 + 주문 + 회원 조회
        Payment payment = paymentRepository.findByIdAndOrderMemberId(paymentId, memberId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.PAYMENT_NOT_FOUND));

        return PaymentResponse.of(payment);
    }

    /**
     * 주문에 대한 결제 내역 전체 조회
     */
    public List<PaymentResponse> getPaymentsByOrder(Long memberId, Long orderId) {
        // 주문 내역 + 회원 조회
        Order order = orderRepository.findByIdAndMemberId(orderId, memberId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.ORDER_NOT_FOUND));

        // 주문에 대한 결제 목록 조회
        List<Payment> payments = paymentRepository.findAllByOrderIdOrderByCreatedAtDesc(order.getId());

        return payments.stream()
                .map(PaymentResponse::of)
                .toList();
    }

}
