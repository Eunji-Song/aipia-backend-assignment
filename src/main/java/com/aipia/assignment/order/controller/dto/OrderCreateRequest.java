package com.aipia.assignment.order.controller.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record OrderCreateRequest(
        Long memberId,
        @NotEmpty List<Item> items
) {
    public record Item(
            @NotBlank String itemName,
            @Min(1) long unitPrice,
            @Min(1) int quantity
    ) {}
}