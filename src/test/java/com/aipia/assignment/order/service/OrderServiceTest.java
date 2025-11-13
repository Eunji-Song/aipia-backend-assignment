package com.aipia.assignment.order.service;

import com.aipia.assignment.common.exception.BadRequestException;
import com.aipia.assignment.common.exception.NotFoundException;
import com.aipia.assignment.member.domain.Member;
import com.aipia.assignment.member.repository.MemberRepository;
import com.aipia.assignment.order.controller.dto.OrderCreateRequest;
import com.aipia.assignment.order.controller.dto.OrderResponse;
import com.aipia.assignment.order.controller.dto.OrderSummaryResponse;
import com.aipia.assignment.order.domain.Order;
import com.aipia.assignment.order.domain.OrderItem;
import com.aipia.assignment.order.domain.OrderStatusLog;
import com.aipia.assignment.order.domain.enums.OrderStatus;
import com.aipia.assignment.order.repository.OrderRepository;
import com.aipia.assignment.order.repository.OrderStatusLogRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    MemberRepository memberRepository;

    @Mock
    OrderRepository orderRepository;

    @Mock
    OrderStatusLogRepository orderStatusLogRepository;

    @InjectMocks
    OrderService orderService;

    @Nested
    @DisplayName("주문 생성")
    class CreateOrderTests {

        @Test
        @DisplayName("주문 생성 성공")
        void createOrder_whenValidRequest_thenSuccess() {
            // Given
            // 회원 정보 생성
            var member = Member.builder()
                    .id(1L)
                    .email("test@example.com")
                    .name("홍길동")
                    .passwordHash("HashPw")
                    .build();

            // 주문 요청 생성
            var req = new OrderCreateRequest(
                    member.getId(),
                    List.of(
                            new OrderCreateRequest.Item("상품A", 1000L, 2),
                            new OrderCreateRequest.Item("상품B", 500L, 1)
                    )
            );

            given(memberRepository.findById(member.getId())).willReturn(Optional.of(member));

            given(orderRepository.save(any(Order.class))).willAnswer(invocation -> {
                Order order = invocation.getArgument(0);
                return Order.builder()
                        .id(11L)
                        .member(order.getMember())
                        .totalAmount(order.getTotalAmount())
                        .status(order.getStatus())
                        .items(order.getItems())
                        .build();
            });

            given(orderStatusLogRepository.save(any(OrderStatusLog.class))).willAnswer(returnsFirstArg());

            // When
            OrderResponse res = orderService.createOrder(req);

            // Then
            assertAll(
                    () -> assertNotNull(res),
                    () -> assertEquals(11L, res.id()),
                    () -> assertEquals(member.getId(), res.memberId()),
                    () -> assertEquals(2500L, res.totalAmount()),
                    () -> assertEquals(OrderStatus.CREATED, res.status()),
                    () -> assertEquals(2, res.items().size()),
                    () -> assertEquals("상품A", res.items().get(0).itemName())
            );

            then(memberRepository).should().findById(member.getId());

            var orderCaptor = ArgumentCaptor.forClass(Order.class);
            then(orderRepository).should().save(orderCaptor.capture());

            Order savedOrder = orderCaptor.getValue();
            assertAll(
                    () -> assertEquals(2500L, savedOrder.getTotalAmount()),
                    () -> assertEquals(OrderStatus.CREATED, savedOrder.getStatus()),
                    () -> assertEquals(2, savedOrder.getItems().size())
            );

            var logCaptor = ArgumentCaptor.forClass(OrderStatusLog.class);
            then(orderStatusLogRepository).should().save(logCaptor.capture());

            OrderStatusLog log = logCaptor.getValue();
            assertAll(
                    () -> assertNotNull(log),
                    () -> assertEquals(savedOrder.getTotalAmount(), log.getOrder().getTotalAmount()),
                    () -> assertEquals(OrderStatus.CREATED, log.getNewStatus()),
                    () -> assertNull(log.getPreviousStatus())
            );
        }

        @Test
        @DisplayName("주문 생성 실패 - 아이템 정보 미존재")
        void createOrder_whenItemsEmpty_thenFail() {
            // Given
            var req = new OrderCreateRequest(
                    1L,
                    null
            );

            // When & Then
            assertThrows(BadRequestException.class, () -> orderService.createOrder(req));

            then(memberRepository).shouldHaveNoInteractions();
            then(orderRepository).shouldHaveNoInteractions();
            then(orderStatusLogRepository).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("주문 생성 실패 - 금액을 음수로 입력")
        void createOrder_whenUnitPriceNegative_thenFail() {
            // Given
            var req = new OrderCreateRequest(
                    1L,
                    List.of(
                            new OrderCreateRequest.Item("상품A", -1000L, 2)
                    )
            );

            // When & Then
            assertThrows(BadRequestException.class, () -> orderService.createOrder(req));

            then(memberRepository).shouldHaveNoInteractions();
            then(orderRepository).shouldHaveNoInteractions();
            then(orderStatusLogRepository).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("주문 생성 실패 - 수량을 0 또는 음수로 입력")
        void createOrder_whenQuantityInvalid_thenFail() {
            // Given
            var req = new OrderCreateRequest(
                    1L,
                    List.of(
                            new OrderCreateRequest.Item("상품A", 1000L, 0)
                    )
            );

            // When & Then
            assertThrows(BadRequestException.class, () -> orderService.createOrder(req));

            then(memberRepository).shouldHaveNoInteractions();
            then(orderRepository).shouldHaveNoInteractions();
            then(orderStatusLogRepository).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("주문 생성 실패 - 회원 정보 미존재")
        void createOrder_whenMemberNotFound_thenFail() {
            // Given
            Long memberId = 999L;

            var req = new OrderCreateRequest(
                    memberId,
                    List.of(
                            new OrderCreateRequest.Item("상품A", 1000L, 2),
                            new OrderCreateRequest.Item("상품B", 500L, 1)
                    )
            );

            given(memberRepository.findById(memberId)).willReturn(Optional.empty());

            // When & Then
            assertThrows(NotFoundException.class, () -> orderService.createOrder(req));

            then(orderRepository).shouldHaveNoInteractions();
            then(orderStatusLogRepository).shouldHaveNoInteractions();
        }
    }


    @Nested
    @DisplayName("주문 목록 조회")
    class GetMemberOrdersTests {

        @Test
        @DisplayName("주문 목록 조회 - 데이터가 없는 경우")
        void getMemberOrders_whenNoOrders_thenReturnEmptyList() {
            // Given
            Long memberId = 1L;

            given(memberRepository.findById(memberId))
                    .willReturn(
                            Optional.of(
                                    Member.builder()
                                            .id(memberId)
                                            .email("user@test.com")
                                            .name("홍길동")
                                            .passwordHash("HashPw")
                                            .build()
                            ));

            given(orderRepository.findAllByMemberIdOrderByCreatedAtDesc(memberId))
                    .willReturn(List.of());

            // When
            List<OrderSummaryResponse> orders = orderService.getMemberOrders(memberId);

            // Then
            assertNotNull(orders);
            assertTrue(orders.isEmpty());

            then(memberRepository).should().findById(memberId);
            then(orderRepository).should().findAllByMemberIdOrderByCreatedAtDesc(memberId);
        }

        @Test
        @DisplayName("주문 목록 조회 - 데이터가 존재하는 경우")
        void getMemberOrders_whenOrdersExist_thenReturnList() {
            // Given
            Long memberId = 1L;

            Member member = Member.builder()
                    .id(memberId)
                    .email("user@test.com")
                    .name("홍길동")
                    .passwordHash("HashPw")
                    .build();

            given(memberRepository.findById(memberId)).willReturn(Optional.of(member));

            Order order1 = Order.builder()
                    .id(10L)
                    .member(member)
                    .totalAmount(2000L)
                    .status(OrderStatus.CREATED)
                    .build();

            order1.getItems().add(
                    OrderItem.builder()
                            .order(order1)
                            .itemName("상품A")
                            .unitPrice(1000L)
                            .quantity(2)
                            .build()
            );

            Order order2 = Order.builder()
                    .id(20L)
                    .member(member)
                    .totalAmount(5000L)
                    .status(OrderStatus.CREATED)
                    .build();

            order2.getItems().add(
                    OrderItem.builder()
                            .order(order2)
                            .itemName("상품B")
                            .unitPrice(2500L)
                            .quantity(2)
                            .build()
            );

            given(orderRepository.findAllByMemberIdOrderByCreatedAtDesc(memberId))
                    .willReturn(List.of(order2, order1)); // 최신순

            // When
            List<OrderSummaryResponse> result = orderService.getMemberOrders(memberId);

            // Then
            assertEquals(2, result.size());
            assertEquals(20L, result.get(0).id());
            assertEquals(10L, result.get(1).id());

            then(memberRepository).should().findById(memberId);
            then(orderRepository).should().findAllByMemberIdOrderByCreatedAtDesc(memberId);
        }
    }

    @Nested
    @DisplayName("주문 상세 조회")
    class GetOrderTests {

        @Test
        @DisplayName("주문 상세 조회 성공")
        void getOrder_whenExists_thenSuccess() {
            // Given
            Long orderId = 10L;

            var member = Member.builder()
                    .id(1L)
                    .email("test@example.com")
                    .name("홍길동")
                    .passwordHash("ENC")
                    .build();

            var item1 = OrderItem.builder()
                    .id(100L)
                    .order(null)
                    .itemName("상품A")
                    .unitPrice(1000L)
                    .quantity(1)
                    .build();

            var order = Order.builder()
                    .id(orderId)
                    .member(member)
                    .totalAmount(1000L)
                    .status(OrderStatus.CREATED)
                    .items(List.of(item1))
                    .build();

            given(orderRepository.findByIdAndMemberId(orderId, member.getId())).willReturn(Optional.of(order));

            // When
            OrderResponse res = orderService.getOrder(orderId, member.getId());

            // Then
            assertAll(
                    () -> assertNotNull(res),
                    () -> assertEquals(orderId, res.id()),
                    () -> assertEquals(member.getId(), res.memberId()),
                    () -> assertEquals(1000L, res.totalAmount()),
                    () -> assertEquals(1, res.items().size()),
                    () -> assertEquals("상품A", res.items().get(0).itemName())
            );

            then(orderRepository).should().findByIdAndMemberId(orderId,member.getId());
        }

        @Test
        @DisplayName("주문 상세 조회 실패 - 주문 내역 미존재")
        void getOrder_whenOrderNotFound_thenFail() {
            // Given
            Long orderId = 999L;
            Long memberId = 1L;

            given(orderRepository.findByIdAndMemberId(orderId, memberId)).willReturn(Optional.empty());

            // When & Then
            assertThrows(NotFoundException.class, () -> orderService.getOrder(orderId, memberId));

            then(orderRepository).should().findByIdAndMemberId(orderId, memberId);

            then(orderRepository).shouldHaveNoMoreInteractions();
        }
    }
}