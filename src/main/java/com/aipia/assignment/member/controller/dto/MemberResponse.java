package com.aipia.assignment.member.controller.dto;

public record MemberResponse(
        Long id,
        String email,
        String name
) {}