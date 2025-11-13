package com.aipia.assignment.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(T data) {
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(data);
    }
}