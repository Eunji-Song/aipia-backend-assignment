package com.aipia.assignment.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(String code, String message, int status) {

    public static ApiErrorResponse of(ErrorCode errorCode) {
        return new ApiErrorResponse(
                errorCode.code(),
                errorCode.message(),
                errorCode.status().value()
        );
    }

    public static ApiErrorResponse of(ErrorCode errorCode, String message) {
        return new ApiErrorResponse(
                errorCode.code(),
                (message != null && !message.isBlank()) ? message : errorCode.message(),
                errorCode.status().value()
        );
    }
}