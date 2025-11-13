package com.aipia.assignment.member.service;

import com.aipia.assignment.common.exception.ConflictException;
import com.aipia.assignment.common.exception.NotFoundException;
import com.aipia.assignment.member.controller.dto.LoginRequest;
import com.aipia.assignment.member.controller.dto.MemberResponse;
import com.aipia.assignment.member.controller.dto.MemberSignupRequest;
import com.aipia.assignment.member.domain.Member;
import com.aipia.assignment.member.repository.MemberRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    MemberRepository memberRepository;

    @Mock
    PasswordEncoder passwordEncoder;

    @InjectMocks
    MemberService memberService;

    @Nested
    @DisplayName("회원가입")
    class SignUpTests {

        @Test
        @DisplayName("회원가입 성공")
        void signUp_whenValidRequest_thenSuccess() {
            // given
            var req = new MemberSignupRequest("test@example.com", "홍길동", "password123");

            given(memberRepository.existsByEmail(req.email())).willReturn(false);
            given(passwordEncoder.encode("password123")).willReturn("ENCODED_PASS");
            given(memberRepository.save(any(Member.class))).willAnswer(returnsFirstArg());

            // when
            MemberResponse res = memberService.signUp(req);

            // then
            assertAll(
                    () -> assertNotNull(res),
                    () -> assertEquals(req.email(), res.email()),
                    () -> assertEquals(req.name(), res.name())
            );

            var captor = ArgumentCaptor.forClass(Member.class);
            then(passwordEncoder).should().encode(req.password());
            then(memberRepository).should().save(captor.capture());

            var saved = captor.getValue();
            assertAll(
                    () -> assertEquals("ENCODED_PASS", saved.getPasswordHash()),
                    () -> assertEquals(req.email(), saved.getEmail()),
                    () -> assertEquals(req.name(), saved.getName())
            );
        }

        @Test
        @DisplayName("회원가입 실패 - 이메일 중복")
        void signUp_whenEmailAlreadyExists_thenFail() {
            // given
            var req = new MemberSignupRequest("test@example.com", "홍길동", "password123");
            given(memberRepository.existsByEmail(req.email())).willReturn(true);

            // when & then
            assertThrows(ConflictException.class, () -> memberService.signUp(req));

            then(memberRepository).should().existsByEmail(req.email());
            // Repository 호출 여부 확인
            then(memberRepository).shouldHaveNoMoreInteractions();
            then(passwordEncoder).shouldHaveNoInteractions();
        }
    }

    @Nested
    @DisplayName("로그인")
    class LoginTests {

        @Test
        @DisplayName("로그인 성공")
        void login_whenValidCredential_thenSuccess() {
            // given
            var req = new LoginRequest("test@example.com", "password123");
            var encodedPassword = "ENCODED_PASS";

            var member = Member.builder()
                    .id(1L)
                    .email(req.email())
                    .name("홍길동")
                    .passwordHash(encodedPassword)
                    .build();

            given(memberRepository.findByEmail(req.email())).willReturn(Optional.of(member));
            given(passwordEncoder.matches(req.password(), encodedPassword)).willReturn(true);

            // when
            MemberResponse res = memberService.login(req);

            // then
            assertAll(
                    () -> assertNotNull(res),
                    () -> assertEquals(member.getId(), res.id()),
                    () -> assertEquals(member.getEmail(), res.email()),
                    () -> assertEquals(member.getName(), res.name())
            );

            then(memberRepository).should().findByEmail(req.email());
            then(passwordEncoder).should().matches(req.password(), encodedPassword);
        }

        @Test
        @DisplayName("로그인 실패 - 계정 정보 불일치")
        void login_whenPasswordMismatch_thenFail() {
            // given
            var req = new LoginRequest("test@example.com", "wrongPass");
            var member = Member.builder()
                    .id(1L)
                    .email(req.email())
                    .name("홍길동")
                    .passwordHash("ENCODED_PASS")
                    .build();

            given(memberRepository.findByEmail(req.email())).willReturn(Optional.of(member));
            given(passwordEncoder.matches(req.password(), "ENCODED_PASS")).willReturn(false);

            // when & then
            assertThrows(ConflictException.class, () -> memberService.login(req));

            then(passwordEncoder).should().matches(req.password(), "ENCODED_PASS");
        }
    }

    @Nested
    @DisplayName("회원 상세 조회")
    class GetMemberInfoTests {

        @Test
        @DisplayName("회원 상세 조회 성공")
        void getMemberInfo_whenMemberExists_thenSuccess() {
            // given
            Long memberId = 1L;
            var member = Member.builder()
                    .id(memberId)
                    .email("test@example.com")
                    .name("홍길동")
                    .passwordHash("ENCODED_PASS")
                    .build();

            given(memberRepository.findById(memberId)).willReturn(Optional.of(member));

            // when
            MemberResponse res = memberService.getMemberInfo(memberId);

            // then
            assertAll(
                    () -> assertEquals(memberId, res.id()),
                    () -> assertEquals(member.getEmail(), res.email()),
                    () -> assertEquals(member.getName(), res.name())
            );

            then(memberRepository).should().findById(memberId);
        }

        @Test
        @DisplayName("회원 조회 실패 - 회원 정보 미존재")
        void getMemberInfo_whenNotFound_thenFail() {
            // given
            given(memberRepository.findById(999L)).willReturn(Optional.empty());

            // when & then
            assertThrows(NotFoundException.class, () -> memberService.getMemberInfo(999L));

            then(memberRepository).should().findById(999L);
        }
    }
}