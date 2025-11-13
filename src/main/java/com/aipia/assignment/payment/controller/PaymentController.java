package com.aipia.assignment.payment.controller;

import com.aipia.assignment.common.exception.ApiResponse;
import com.aipia.assignment.payment.controller.dto.PaymentRequest;
import com.aipia.assignment.payment.controller.dto.PaymentResponse;
import com.aipia.assignment.payment.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    // 결제 요청
    @PostMapping
    public ResponseEntity<ApiResponse<PaymentResponse>> pay(
            @RequestBody PaymentRequest request
    ) {
        PaymentResponse res = paymentService.pay(request);
        return ResponseEntity.ok(ApiResponse.success(res));
    }

    // 결제 단건 조회
    @GetMapping("/{paymentId}")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPayment(
            @RequestParam Long memberId,
            @PathVariable Long paymentId
    ) {
        PaymentResponse res = paymentService.getPayment(memberId, paymentId);
        return ResponseEntity.ok(ApiResponse.success(res));
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getPaymentsByOrder(
            @RequestParam Long memberId,
            @PathVariable Long orderId
    ) {
        List<PaymentResponse> res = paymentService.getPaymentsByOrder(memberId, orderId);
        return ResponseEntity.ok(ApiResponse.success(res));
    }
}