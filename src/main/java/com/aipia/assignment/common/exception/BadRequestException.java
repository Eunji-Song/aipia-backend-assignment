package com.aipia.assignment.common.exception;

public class BadRequestException extends BusinessException {
    public BadRequestException(String message) {
        super(ErrorCode.INVALID_INPUT, message);
    }

    public BadRequestException(ErrorCode code) {
        super(code, code.message());
    }

    public BadRequestException(ErrorCode code, String message) {
        super(code, message);
    }
}