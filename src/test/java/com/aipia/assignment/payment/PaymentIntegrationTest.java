package com.aipia.assignment.payment;

import com.aipia.assignment.common.exception.ErrorCode;
import com.aipia.assignment.member.domain.Member;
import com.aipia.assignment.member.repository.MemberRepository;
import com.aipia.assignment.order.domain.Order;
import com.aipia.assignment.order.domain.OrderItem;
import com.aipia.assignment.order.domain.enums.OrderStatus;
import com.aipia.assignment.order.repository.OrderRepository;
import com.aipia.assignment.payment.controller.dto.PaymentRequest;
import com.aipia.assignment.payment.domain.Payment;
import com.aipia.assignment.payment.domain.PaymentStatusLog;
import com.aipia.assignment.payment.domain.enums.PaymentMethod;
import com.aipia.assignment.payment.domain.enums.PaymentStatus;
import com.aipia.assignment.payment.repository.PaymentRepository;
import com.aipia.assignment.payment.repository.PaymentStatusLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Rollback
class PaymentIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    PaymentRepository paymentRepository;

    @Autowired
    PaymentStatusLogRepository paymentStatusLogRepository;

    @Nested
    @DisplayName("결제 요청 API")
    class RequestPaymentApiTests {

        @Test
        @DisplayName("결제 요청 성공")
        void pay_whenValidRequest_thenSuccess() throws Exception {
            // given - 회원 + 주문 + 아이템 생성
            Member member = memberRepository.save(
                    Member.builder()
                            .email("paytest@example.com")
                            .name("홍길동")
                            .passwordHash("ENC")
                            .build()
            );

            OrderItem item = OrderItem.builder()
                    .itemName("상품A")
                    .unitPrice(1000L)
                    .quantity(2)
                    .build();

            Order order = Order.builder()
                    .member(member)
                    .totalAmount(2000L)
                    .status(OrderStatus.CREATED)
                    .build();
            order.getItems().add(item);
            item.setOrder(order);

            order = orderRepository.save(order);

            PaymentRequest req = new PaymentRequest(
                    member.getId(),
                    order.getId(),
                    2000L,
                    PaymentMethod.CARD,
                    "PAY-KEY-INT-001"
            );

            // when & then
            mockMvc.perform(post("/api/payments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").exists())
                    .andExpect(jsonPath("$.data.orderId").value(order.getId()))
                    .andExpect(jsonPath("$.data.amount").value(2000L))
                    .andExpect(jsonPath("$.data.method").value("CARD"))
                    .andExpect(jsonPath("$.data.status").value("SUCCEEDED"));

            // 주문 상태 확인
            Order reloaded = orderRepository.findById(order.getId()).orElseThrow();
            assertThat(reloaded.getStatus()).isEqualTo(OrderStatus.PAID);

            // 결제 로그 저장 여부 확인
            List<Payment> payments = paymentRepository.findAll();
            assertThat(payments).hasSize(1);
            List<PaymentStatusLog> logs = paymentStatusLogRepository.findAll();
            assertThat(logs).isNotEmpty();
        }

        @Test
        @DisplayName("결제 실패 - 결제 금액 불일치")
        void pay_whenAmountMismatch_thenBadRequest() throws Exception {
            // given
            Member member = memberRepository.save(
                    Member.builder()
                            .email("amounttest@example.com")
                            .name("이순신")
                            .passwordHash("ENC")
                            .build()
            );

            Order order = orderRepository.save(
                    Order.builder()
                            .member(member)
                            .totalAmount(2000L)
                            .status(OrderStatus.CREATED)
                            .build()
            );

            PaymentRequest req = new PaymentRequest(
                    member.getId(),
                    order.getId(),
                    3000L, // 불일치 금액
                    PaymentMethod.CARD,
                    "PAY-KEY-INT-002"
            );

            // when & then
            mockMvc.perform(post("/api/payments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ErrorCode.PAYMENT_AMOUNT_MISMATCH.code()))
                    .andExpect(jsonPath("$.message").value(ErrorCode.PAYMENT_AMOUNT_MISMATCH.message()));

            // 결제는 생성되지 않아야 함
            assertThat(paymentRepository.findAll()).isEmpty();
        }

        @Test
        @DisplayName("결제 실패 - 주문 내역 미존재")
        void pay_whenOrderNotFound_thenNotFound() throws Exception {
            // given
            Long memberId = 999L;
            Long orderId = 9999L;

            PaymentRequest req = new PaymentRequest(
                    memberId,
                    orderId,
                    2000L,
                    PaymentMethod.CARD,
                    "PAY-KEY-INT-003"
            );

            // when & then
            mockMvc.perform(post("/api/payments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_NOT_FOUND.code()))
                    .andExpect(jsonPath("$.message").value(ErrorCode.ORDER_NOT_FOUND.message()));
        }

        @Test
        @DisplayName("결제 실패 - 멱등키 중복")
        void pay_whenDuplicatePaymentKey_thenBadRequest() throws Exception {
            // given
            Member member = memberRepository.save(
                    Member.builder()
                            .email("dup@example.com")
                            .name("중복테스트")
                            .passwordHash("ENC")
                            .build()
            );

            Order order = orderRepository.save(
                    Order.builder()
                            .member(member)
                            .totalAmount(2000L)
                            .status(OrderStatus.CREATED)
                            .build()
            );

            // 먼저 하나의 결제를 저장해서 멱등키 중복 상태 만들기
            Payment existed = paymentRepository.save(
                    Payment.builder()
                            .order(order)
                            .amount(2000L)
                            .method(PaymentMethod.CARD)
                            .paymentKey("PAY-KEY-INT-004")
                            .status(PaymentStatus.SUCCEEDED)
                            .build()
            );

            PaymentRequest req = new PaymentRequest(
                    member.getId(),
                    order.getId(),
                    2000L,
                    PaymentMethod.CARD,
                    existed.getPaymentKey()
            );

            // when & then
            mockMvc.perform(post("/api/payments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ErrorCode.PAYMENT_DUPLICATE_KEY.code()))
                    .andExpect(jsonPath("$.message").value(ErrorCode.PAYMENT_DUPLICATE_KEY.message()));
        }
    }

    @Nested
    @DisplayName("결제 단건 조회 API")
    class GetPaymentApiTests {

        @Test
        @DisplayName("결제 단건 조회 성공")
        void getPayment_whenExists_thenSuccess() throws Exception {
            // given
            Member member = memberRepository.save(
                    Member.builder()
                            .email("singlepay@example.com")
                            .name("홍길동")
                            .passwordHash("ENC")
                            .build()
            );

            Order order = orderRepository.save(
                    Order.builder()
                            .member(member)
                            .totalAmount(5000L)
                            .status(OrderStatus.PAID)
                            .build()
            );

            Payment payment = paymentRepository.save(
                    Payment.builder()
                            .order(order)
                            .amount(5000L)
                            .method(PaymentMethod.CARD)
                            .paymentKey("PAY-KEY-INT-101")
                            .status(PaymentStatus.SUCCEEDED)
                            .build()
            );

            // when & then
            mockMvc.perform(get("/api/payments/{paymentId}", payment.getId())
                            .param("memberId", member.getId().toString())
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(payment.getId()))
                    .andExpect(jsonPath("$.data.orderId").value(order.getId()))
                    .andExpect(jsonPath("$.data.amount").value(5000L))
                    .andExpect(jsonPath("$.data.status").value("SUCCEEDED"))
                    .andExpect(jsonPath("$.data.paymentKey").value("PAY-KEY-INT-101"));
        }

        @Test
        @DisplayName("결제 단건 조회 실패 - 결제 내역 미존재")
        void getPayment_whenNotFound_then404() throws Exception {
            // given
            Long memberId = 1L;
            Long paymentId = 9999L;

            // when & then
            mockMvc.perform(get("/api/payments/{paymentId}", paymentId)
                            .param("memberId", memberId.toString())
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value(ErrorCode.PAYMENT_NOT_FOUND.code()))
                    .andExpect(jsonPath("$.message").value(ErrorCode.PAYMENT_NOT_FOUND.message()));
        }
    }

    @Nested
    @DisplayName("주문 결제 내역 목록 조회 API")
    class GetPaymentListApiTests {

        @Test
        @DisplayName("주문에 대한 결제 목록 조회 - 데이터가 없는 경우 빈 배열 반환")
        void getPaymentsByOrder_whenNoPayments_thenEmptyList() throws Exception {
            // given
            Member member = memberRepository.save(
                    Member.builder()
                            .email("nopay@example.com")
                            .name("홍길동")
                            .passwordHash("ENC")
                            .build()
            );

            Order order = orderRepository.save(
                    Order.builder()
                            .member(member)
                            .totalAmount(3000L)
                            .status(OrderStatus.CREATED)
                            .build()
            );

            // when & then
            mockMvc.perform(get("/api/payments/orders/{orderId}", order.getId())
                            .param("memberId", member.getId().toString())
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(0));
        }

        @Test
        @DisplayName("주문에 대한 결제 목록 조회 - 데이터가 존재하는 경우")
        void getPaymentsByOrder_whenPaymentsExist_thenReturnList() throws Exception {
            // given
            Member member = memberRepository.save(
                    Member.builder()
                            .email("listpay@example.com")
                            .name("이순신")
                            .passwordHash("ENC")
                            .build()
            );

            Order order = orderRepository.save(
                    Order.builder()
                            .member(member)
                            .totalAmount(4000L)
                            .status(OrderStatus.PAID)
                            .build()
            );

            // 두 개의 결제 내역 생성
            Payment p1 = paymentRepository.save(
                    Payment.builder()
                            .order(order)
                            .amount(4000L)
                            .method(PaymentMethod.CARD)
                            .paymentKey("PAY-KEY-INT-201")
                            .status(PaymentStatus.SUCCEEDED)
                            .build()
            );

            Payment p2 = paymentRepository.save(
                    Payment.builder()
                            .order(order)
                            .amount(4000L)
                            .method(PaymentMethod.CARD)
                            .paymentKey("PAY-KEY-INT-202")
                            .status(PaymentStatus.SUCCEEDED)
                            .build()
            );

            // when & then
            mockMvc.perform(get("/api/payments/orders/{orderId}", order.getId())
                            .param("memberId", member.getId().toString())
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(2));
        }

        @Test
        @DisplayName("주문에 대한 결제 목록 조회 실패 - 주문 내역 미존재")
        void getPaymentsByOrder_whenOrderNotFound_then404() throws Exception {
            // given
            Long memberId = 1L;
            Long orderId = 9999L;

            // when & then
            mockMvc.perform(get("/api/payments/orders/{orderId}", orderId)
                            .param("memberId", memberId.toString())
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_NOT_FOUND.code()))
                    .andExpect(jsonPath("$.message").value(ErrorCode.ORDER_NOT_FOUND.message()));
        }
    }
}