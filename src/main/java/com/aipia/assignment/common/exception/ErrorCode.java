package com.aipia.assignment.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    // 400
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "요청 형식이 올바르지 않습니다."),
    PAYMENT_AMOUNT_MISMATCH(HttpStatus.BAD_REQUEST, "P001", "결제 금액이 주문 합계와 일치하지 않습니다."),
    PAYMENT_DUPLICATE_KEY(HttpStatus.BAD_REQUEST, "P002", "이미 처리된 결제요청입니다(멱등키 중복)."),

    // 401/403
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "A001", "인증이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "A002", "접근 권한이 없습니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "A003", "이메일 또는 비밀번호가 올바르지 않습니다."),

    // 404
    NOT_FOUND(HttpStatus.NOT_FOUND, "C404", "대상을 찾을 수 없습니다."),
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "M404", "회원을 찾을 수 없습니다."),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "O404", "주문을 찾을 수 없습니다."),
    PAYMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "P404", "결제를 찾을 수 없습니다."),

    // 405
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "C405", "허용되지 않은 메서드입니다."),

    // 409
    CONFLICT(HttpStatus.CONFLICT, "C409", "요청이 현재 리소스 상태와 충돌합니다."),
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "M409", "이미 사용 중인 이메일입니다."),
    PASSWORD_MISMATCH(HttpStatus.CONFLICT, "M410", "비밀번호가 일치하지 않습니다."),
    OPTIMISTIC_LOCK(HttpStatus.CONFLICT, "C410", "동시 처리 충돌이 발생했습니다."),

    // 500
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "S000", "일시적인 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }

    public HttpStatus status() { return status; }
    public String code() { return code; }
    public String message() { return message; }
}