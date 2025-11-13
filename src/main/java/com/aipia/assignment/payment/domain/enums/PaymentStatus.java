package com.aipia.assignment.payment.domain.enums;

public enum PaymentStatus {
    REQUESTED,   // 결제 요청
    SUCCEEDED,   // 결제 성공(확정)
    FAILED,      // 결제 실패/거절
    CANCELED     // 결제 취소
}