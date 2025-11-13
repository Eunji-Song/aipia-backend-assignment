package com.aipia.assignment.member.service;

import com.aipia.assignment.common.exception.ConflictException;
import com.aipia.assignment.common.exception.ErrorCode;
import com.aipia.assignment.common.exception.NotFoundException;
import com.aipia.assignment.member.controller.dto.LoginRequest;
import com.aipia.assignment.member.controller.dto.MemberResponse;
import com.aipia.assignment.member.controller.dto.MemberSignupRequest;
import com.aipia.assignment.member.domain.Member;
import com.aipia.assignment.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * 회원가입 처리
     */
    public MemberResponse signUp(MemberSignupRequest req) {
        // 이메일 중복 검증
        if (memberRepository.existsByEmail(req.email())) {
            throw new ConflictException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }

        // 패스워드 암호화
        String pw = passwordEncoder.encode(req.password());

        // 엔티티 생성
        Member member = Member.builder()
                .email(req.email())
                .name(req.name())
                .passwordHash(pw)
                .build();

        Member saved = memberRepository.save(member);

        return new MemberResponse(saved.getId(), saved.getEmail(), saved.getName());
    }

    /**
     * 로그인 처리
     */
    public MemberResponse login(LoginRequest req) {
        // 이메일 조회
        Member member = memberRepository.findByEmail(req.email())
                .orElseThrow(() -> new NotFoundException(ErrorCode.MEMBER_NOT_FOUND));

        // 패스워드 검증
        if (!passwordEncoder.matches(req.password(), member.getPasswordHash())) {
            throw new ConflictException(ErrorCode.PASSWORD_MISMATCH);
        }

        return new MemberResponse(member.getId(), member.getEmail(), member.getName());
    }

    /**
     * 회원 단건 조회
     */
    @Transactional(readOnly = true)
    public MemberResponse getMemberInfo(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.MEMBER_NOT_FOUND));

        return new MemberResponse(member.getId(), member.getEmail(), member.getName());
    }

}