package com.aipia.assignment.order;

import com.aipia.assignment.common.exception.ErrorCode;
import com.aipia.assignment.member.domain.Member;
import com.aipia.assignment.member.repository.MemberRepository;
import com.aipia.assignment.order.controller.dto.OrderCreateRequest;
import com.aipia.assignment.order.domain.Order;
import com.aipia.assignment.order.domain.OrderItem;
import com.aipia.assignment.order.domain.enums.OrderStatus;
import com.aipia.assignment.order.repository.OrderRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Rollback
class OrderIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    OrderRepository orderRepository;

    @Nested
    @DisplayName("주문 생성 API")
    class CreateOrderApi {

        @Test
        @DisplayName("주문 생성 성공")
        void createOrder_whenValidRequest_thenSuccess() throws Exception {
            // given
            Member member = memberRepository.save(
                    Member.builder()
                            .email("orderuser@test.com")
                            .name("홍만두")
                            .passwordHash("ENC")
                            .build()
            );

            OrderCreateRequest req = new OrderCreateRequest(
                    member.getId(),
                    List.of(
                            new OrderCreateRequest.Item("상품A", 1000L, 2),
                            new OrderCreateRequest.Item("상품B", 500L, 1)
                    )
            );

            // when & then
            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.memberId").value(member.getId()))
                    .andExpect(jsonPath("$.data.totalAmount").value(2500L))
                    .andExpect(jsonPath("$.data.items.length()").value(2))
                    .andExpect(jsonPath("$.data.items[0].itemName").value("상품A"));
        }

        @Test
        @DisplayName("주문 생성 실패 - 회원 정보 미존재")
        void createOrder_whenMemberNotFound_thenFail() throws Exception {
            // given
            OrderCreateRequest req = new OrderCreateRequest(
                    9999L,
                    List.of(
                            new OrderCreateRequest.Item("상품A", 1000L, 2)
                    )
            );

            // when & then
            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value(ErrorCode.MEMBER_NOT_FOUND.code()))
                    .andExpect(jsonPath("$.message").value(ErrorCode.MEMBER_NOT_FOUND.message()));
        }
    }


    @Nested
    @DisplayName("회원 주문 목록 조회 API")
    class GetMemberOrdersApi {

        @Test
        @DisplayName("주문 목록 조회 - 데이터가 없는 경우 빈 배열 반환")
        void getMemberOrders_whenNoOrders_thenEmptyList() throws Exception {
            // given : 회원은 있으나 주문이 없는 상태
            Member member = memberRepository.save(
                    Member.builder()
                            .email("noorder@test.com")
                            .name("주문없음")
                            .passwordHash("ENC")
                            .build()
            );

            // when & then
            mockMvc.perform(get("/api/orders")
                            .param("memberId", member.getId().toString())
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(0));
        }

        @Test
        @DisplayName("주문 목록 조회 - 데이터가 존재하는 경우")
        void getMemberOrders_whenOrdersExist_thenReturnList() throws Exception {
            // given
            Member member = memberRepository.save(
                    Member.builder()
                            .email("orderlist@test.com")
                            .name("주문고객")
                            .passwordHash("ENC")
                            .build()
            );

            // 주문 1 생성
            Order order1 = Order.builder()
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
            order1 = orderRepository.save(order1);

            // 주문 2 생성
            Order order2 = Order.builder()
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
            order2 = orderRepository.save(order2);

            // when & then
            mockMvc.perform(get("/api/orders")
                            .param("memberId", member.getId().toString())
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(2))
                    .andExpect(jsonPath("$.data[0].id").value(order2.getId()))
                    .andExpect(jsonPath("$.data[1].id").value(order1.getId()));
        }
    }

    @Nested
    @DisplayName("주문 단건 조회 API")
    class GetOrderApi {

        @Test
        @DisplayName("주문 단건 조회 - 성공")
        void getOrder_whenExists_thenSuccess() throws Exception {
            // given : 회원 + 주문 + 주문 아이템 생성
            Member member = memberRepository.save(
                    Member.builder()
                            .email("detail@test.com")
                            .name("상세고객")
                            .passwordHash("ENC")
                            .build()
            );

            Order order = Order.builder()
                    .member(member)
                    .totalAmount(3000L)
                    .status(OrderStatus.CREATED)
                    .build();

            order.getItems().add(
                    OrderItem.builder()
                            .order(order)
                            .itemName("상세상품A")
                            .unitPrice(1500L)
                            .quantity(2)
                            .build()
            );

            order = orderRepository.save(order);

            // when & then
            mockMvc.perform(get("/api/orders/{orderId}", order.getId())
                            .param("memberId", member.getId().toString())
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(order.getId()))
                    .andExpect(jsonPath("$.data.memberId").value(member.getId()))
                    .andExpect(jsonPath("$.data.totalAmount").value(3000L))
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].itemName").value("상세상품A"));
        }

        @Test
        @DisplayName("주문 단건 조회 - 주문 미존재")
        void getOrder_whenNotFound_thenFail() throws Exception {
            // given
            Long notExistOrderId = 9999L;
            Long memberId = 1L;

            // when & then
            mockMvc.perform(get("/api/orders/{orderId}", notExistOrderId)
                            .param("memberId", memberId.toString())
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value(ErrorCode.ORDER_NOT_FOUND.code()))
                    .andExpect(jsonPath("$.message").value(ErrorCode.ORDER_NOT_FOUND.message()));
        }
    }
}