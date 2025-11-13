package com.aipia.assignment.payment.service;

import com.aipia.assignment.common.exception.BadRequestException;
import com.aipia.assignment.common.exception.ConflictException;
import com.aipia.assignment.common.exception.NotFoundException;
import com.aipia.assignment.member.domain.Member;
import com.aipia.assignment.member.repository.MemberRepository;
import com.aipia.assignment.order.domain.Order;
import com.aipia.assignment.order.domain.OrderItem;
import com.aipia.assignment.order.domain.enums.OrderStatus;
import com.aipia.assignment.order.repository.OrderRepository;
import com.aipia.assignment.order.repository.OrderStatusLogRepository;
import com.aipia.assignment.payment.controller.dto.PaymentRequest;
import com.aipia.assignment.payment.controller.dto.PaymentResponse;
import com.aipia.assignment.payment.domain.Payment;
import com.aipia.assignment.payment.domain.PaymentStatusLog;
import com.aipia.assignment.payment.domain.enums.PaymentMethod;
import com.aipia.assignment.payment.domain.enums.PaymentStatus;
import com.aipia.assignment.payment.repository.PaymentRepository;
import com.aipia.assignment.payment.repository.PaymentStatusLogRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    MemberRepository memberRepository;

    @Mock
    OrderRepository orderRepository;

    @Mock
    OrderStatusLogRepository orderStatusLogRepository;

    @Mock
    PaymentRepository paymentRepository;

    @Mock
    PaymentStatusLogRepository paymentStatusLogRepository;

    @InjectMocks
    PaymentService paymentService;


    @Nested
    @DisplayName("결제 요청")
    class RequestPaymentTests {

        @Test
        @DisplayName("결제 성공")
        void pay_whenValidRequest_thenSuccess() {
            // given
            var member = Member.builder()
                    .id(1L)
                    .email("test@example.com")
                    .name("테스터")
                    .passwordHash("HashPw")
                    .build();

            var item = OrderItem.builder()
                    .id(100L)
                    .itemName("상품A")
                    .unitPrice(1000L)
                    .quantity(2)
                    .build();

            var order = Order.builder()
                    .id(10L)
                    .member(member)
                    .totalAmount(2000L)
                    .status(OrderStatus.CREATED)
                    .items(List.of(item))
                    .build();

            // 주문 + 회원 검증
            given(orderRepository.findByIdAndMemberId(order.getId(), member.getId())).willReturn(Optional.of(order));

            // 멱등키 중복 아님
            given(paymentRepository.existsByPaymentKey("PAY-KEY-001")).willReturn(false);

            // 결제 저장 시 ID 부여
            given(paymentRepository.save(any(Payment.class)))
                    .willAnswer(invocation -> {
                        Payment p = invocation.getArgument(0);
                        return Payment.builder()
                                .id(99L)
                                .order(p.getOrder())
                                .amount(p.getAmount())
                                .method(p.getMethod())
                                .paymentKey(p.getPaymentKey())
                                .status(p.getStatus())
                                .statusLogs(p.getStatusLogs())
                                .build();
                    });

            var req = new PaymentRequest(
                    member.getId(),
                    order.getId(),
                    2000L,
                    PaymentMethod.CARD,
                    "PAY-KEY-001"
            );

            // when
            PaymentResponse res = paymentService.pay(req);

            // then
            assertAll(
                    () -> assertNotNull(res),
                    () -> assertEquals(99L, res.id()),
                    () -> assertEquals(order.getId(), res.orderId()),
                    () -> assertEquals(2000L, res.amount()),
                    () -> assertEquals(PaymentStatus.SUCCEEDED, res.status())
            );

            then(orderRepository).should().findByIdAndMemberId(order.getId(), member.getId());
            then(paymentRepository).should().existsByPaymentKey("PAY-KEY-001");
            then(paymentRepository).should().save(any(Payment.class));
            then(paymentStatusLogRepository).should().saveAll(anyList());

            // 주문 상태가 PAID 인지 확인
            assertEquals(OrderStatus.PAID, order.getStatus());
        }

        @Test
        @DisplayName("결제 실패 - 금액 불일치")
        void pay_whenAmountMismatch_thenFail() {
            // given
            var member = Member.builder()
                    .id(1L)
                    .email("test@example.com")
                    .name("테스터")
                    .passwordHash("HashPw")
                    .build();

            var order = Order.builder()
                    .id(10L)
                    .member(member)
                    .totalAmount(2000L)
                    .status(OrderStatus.CREATED)
                    .build();

            given(orderRepository.findByIdAndMemberId(order.getId(), member.getId())).willReturn(Optional.of(order));

            // 멱등키 중복 아님
            given(paymentRepository.existsByPaymentKey("PAY-KEY-001")).willReturn(false);

            // 결제 금액 != 주문 금액
            var req = new PaymentRequest(
                    member.getId(),
                    order.getId(),
                    3000L,
                    PaymentMethod.CARD,
                    "PAY-KEY-001"
            );

            // when & then
            assertThrows(BadRequestException.class, () -> paymentService.pay(req));

            then(paymentRepository).should().existsByPaymentKey("PAY-KEY-001");
            then(paymentRepository).should(never()).save(any(Payment.class));
            then(paymentStatusLogRepository).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("결제 실패 - 주문 내역 미존재")
        void pay_whenOrderNotFound_thenFail() {
            // given
            Long memberId = 1L;
            Long orderId = 999L;

            var req = new PaymentRequest(
                    memberId,
                    orderId,
                    2000L,
                    PaymentMethod.CARD,
                    "PAY-KEY-001"
            );

            given(orderRepository.findByIdAndMemberId(orderId, memberId)).willReturn(Optional.empty());

            // when & then
            assertThrows(NotFoundException.class, () -> paymentService.pay(req));

            then(paymentRepository).shouldHaveNoInteractions();
            then(paymentStatusLogRepository).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("결제 실패 - 이미 결제 완료된 주문")
        void pay_whenOrderAlreadyPaid_thenFail() {
            // given
            var member = Member.builder()
                    .id(1L)
                    .email("test@example.com")
                    .name("테스터")
                    .passwordHash("HashPw")
                    .build();

            var order = Order.builder()
                    .id(10L)
                    .member(member)
                    .totalAmount(2000L)
                    .status(OrderStatus.PAID)
                    .build();

            given(orderRepository.findByIdAndMemberId(order.getId(), member.getId())).willReturn(Optional.of(order));

            // 멱등키 중복 검증
            given(paymentRepository.existsByPaymentKey("PAY-KEY-001")).willReturn(false);

            var req = new PaymentRequest(
                    member.getId(),
                    order.getId(),
                    2000L,
                    PaymentMethod.CARD,
                    "PAY-KEY-001"
            );

            // when & then
            assertThrows(ConflictException.class, () -> paymentService.pay(req));

            then(paymentRepository).should().existsByPaymentKey("PAY-KEY-001");
            then(paymentRepository).should(never()).save(any(Payment.class));
            then(paymentStatusLogRepository).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("결제 실패 - 멱등키 중복")
        void pay_whenDuplicatePaymentKey_thenFail() {
            // given
            var member = Member.builder()
                    .id(1L)
                    .email("test@example.com")
                    .name("홍길동")
                    .passwordHash("HashPw")
                    .build();

            var order = Order.builder()
                    .id(10L)
                    .member(member)
                    .totalAmount(2000L)
                    .status(OrderStatus.CREATED)
                    .build();

            given(orderRepository.findByIdAndMemberId(order.getId(), member.getId())).willReturn(Optional.of(order));

            // 멱등키 중복
            given(paymentRepository.existsByPaymentKey("PAY-KEY-001")).willReturn(true);

            var req = new PaymentRequest(
                    member.getId(),
                    order.getId(),
                    2000L,
                    PaymentMethod.CARD,
                    "PAY-KEY-001"
            );

            // when & then
            assertThrows(BadRequestException.class, () -> paymentService.pay(req));

            then(paymentRepository).should().existsByPaymentKey("PAY-KEY-001");
            then(paymentRepository).should(never()).save(any(Payment.class));
            then(paymentStatusLogRepository).shouldHaveNoInteractions();
        }
    }

    @Nested
    @DisplayName("결제 단건 조회")
    class GetPaymentTests {

        @Test
        @DisplayName("결제 단건 조회 성공")
        void getPayment_whenExists_thenSuccess() {
            // given
            Long memberId = 1L;
            Long paymentId = 99L;

            var member = Member.builder()
                    .id(memberId)
                    .email("test@example.com")
                    .name("홍길동")
                    .passwordHash("HashPw")
                    .build();

            var order = Order.builder()
                    .id(10L)
                    .member(member)
                    .totalAmount(2000L)
                    .status(OrderStatus.PAID)
                    .build();

            var payment = Payment.builder()
                    .id(paymentId)
                    .order(order)
                    .amount(2000L)
                    .method(PaymentMethod.CARD)
                    .paymentKey("PAY-KEY-001")
                    .status(PaymentStatus.SUCCEEDED)
                    .build();

            given(paymentRepository.findByIdAndOrderMemberId(paymentId, memberId)).willReturn(Optional.of(payment));

            // when
            PaymentResponse res = paymentService.getPayment(memberId, paymentId);

            // then
            assertAll(
                    () -> assertNotNull(res),
                    () -> assertEquals(paymentId, res.id()),
                    () -> assertEquals(order.getId(), res.orderId()),
                    () -> assertEquals(2000L, res.amount()),
                    () -> assertEquals(PaymentStatus.SUCCEEDED, res.status()),
                    () -> assertEquals("PAY-KEY-001", res.paymentKey())
            );

            then(paymentRepository).should().findByIdAndOrderMemberId(paymentId, memberId);
        }

        @Test
        @DisplayName("결제 단건 조회 실패 - 결제 내역 미존재")
        void getPayment_whenNotFound_thenFail() {
            // given
            Long memberId = 1L;
            Long paymentId = 999L;

            given(paymentRepository.findByIdAndOrderMemberId(paymentId, memberId)).willReturn(Optional.empty());

            // when & then
            assertThrows(NotFoundException.class,
                    () -> paymentService.getPayment(memberId, paymentId));

            then(paymentRepository).should().findByIdAndOrderMemberId(paymentId, memberId);
        }
    }

    @Nested
    @DisplayName("주문에 대한 결제 목록 조회")
    class GetPaymentListTests {

        @Test
        @DisplayName("결제 목록 조회 - 데이터가 없는 경우 빈 리스트 반환")
        void getPaymentsByOrder_whenNoPayments_thenEmptyList() {
            // given
            Long memberId = 1L;
            Long orderId = 10L;

            var member = Member.builder()
                    .id(memberId)
                    .email("test@example.com")
                    .name("홍길동")
                    .passwordHash("HashPw")
                    .build();

            var order = Order.builder()
                    .id(orderId)
                    .member(member)
                    .totalAmount(2000L)
                    .status(OrderStatus.CREATED)
                    .build();

            given(orderRepository.findByIdAndMemberId(orderId, memberId)).willReturn(Optional.of(order));

            given(paymentRepository.findAllByOrderIdOrderByCreatedAtDesc(orderId)).willReturn(List.of());

            // when
            var result = paymentService.getPaymentsByOrder(memberId, orderId);

            // then
            assertNotNull(result);
            assertTrue(result.isEmpty());

            then(orderRepository).should().findByIdAndMemberId(orderId, memberId);
            then(paymentRepository).should().findAllByOrderIdOrderByCreatedAtDesc(orderId);
        }

        @Test
        @DisplayName("결제 목록 조회 - 데이터가 존재하는 경우")
        void getPaymentsByOrder_whenPaymentsExist_thenReturnList() {
            // given
            Long memberId = 1L;
            Long orderId = 10L;

            var member = Member.builder()
                    .id(memberId)
                    .email("test@example.com")
                    .name("홍길동")
                    .passwordHash("HashPw")
                    .build();

            var order = Order.builder()
                    .id(orderId)
                    .member(member)
                    .totalAmount(2000L)
                    .status(OrderStatus.PAID)
                    .build();

            var payment1 = Payment.builder()
                    .id(101L)
                    .order(order)
                    .amount(2000L)
                    .method(PaymentMethod.CARD)
                    .paymentKey("PAY-KEY-001")
                    .status(PaymentStatus.SUCCEEDED)
                    .build();

            var payment2 = Payment.builder()
                    .id(102L)
                    .order(order)
                    .amount(2000L)
                    .method(PaymentMethod.CARD)
                    .paymentKey("PAY-KEY-002")
                    .status(PaymentStatus.SUCCEEDED)
                    .build();

            given(orderRepository.findByIdAndMemberId(orderId, memberId)).willReturn(Optional.of(order));
            given(paymentRepository.findAllByOrderIdOrderByCreatedAtDesc(orderId)).willReturn(List.of(payment2, payment1));

            // when
            var result = paymentService.getPaymentsByOrder(memberId, orderId);

            // then
            assertEquals(2, result.size());
            assertEquals(102L, result.get(0).id());
            assertEquals(101L, result.get(1).id());

            then(orderRepository).should().findByIdAndMemberId(orderId, memberId);
            then(paymentRepository).should().findAllByOrderIdOrderByCreatedAtDesc(orderId);
        }

        @Test
        @DisplayName("결제 목록 조회 실패 - 주문 내역 미존재")
        void getPaymentsByOrder_whenOrderNotFound_thenFail() {
            // given
            Long memberId = 1L;
            Long orderId = 999L;

            given(orderRepository.findByIdAndMemberId(orderId, memberId)).willReturn(Optional.empty());

            // when & then
            assertThrows(NotFoundException.class, () -> paymentService.getPaymentsByOrder(memberId, orderId));

            then(orderRepository).should().findByIdAndMemberId(orderId, memberId);
            then(paymentRepository).shouldHaveNoInteractions();
        }
    }
}