package com.aipia.assignment.member.controller;

import com.aipia.assignment.common.exception.ApiResponse;
import com.aipia.assignment.member.controller.dto.LoginRequest;
import com.aipia.assignment.member.controller.dto.MemberResponse;
import com.aipia.assignment.member.controller.dto.MemberSignupRequest;
import com.aipia.assignment.member.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @PostMapping
    public ResponseEntity<ApiResponse<MemberResponse>> signUp(@Valid @RequestBody MemberSignupRequest req) {
        MemberResponse response = memberService.signUp(req);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<MemberResponse>> login(@Valid @RequestBody LoginRequest req) {
        MemberResponse response = memberService.login(req);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MemberResponse>> getMember(@PathVariable Long id) {
        MemberResponse response = memberService.getMemberInfo(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}