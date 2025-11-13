package com.aipia.assignment.common.exception;

public class NotFoundException extends BusinessException {
    public NotFoundException(String message) {
        super(ErrorCode.NOT_FOUND, message);
    }

    public NotFoundException(ErrorCode code) {
        super(code, code.message());
    }

    public NotFoundException(ErrorCode code, String message) {
        super(code, message);
    }
}