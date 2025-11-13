package com.aipia.assignment.member;

import com.aipia.assignment.common.exception.ErrorCode;
import com.aipia.assignment.member.controller.dto.LoginRequest;
import com.aipia.assignment.member.controller.dto.MemberSignupRequest;
import com.aipia.assignment.member.domain.Member;
import com.aipia.assignment.member.repository.MemberRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Rollback
class MemberIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Nested
    @DisplayName("회원가입 API")
    class SignUpApiTests {

        @Test
        @DisplayName("회원가입 API - 성공")
        void signUp_whenValidRequest_thenSuccess() throws Exception {
            // given
            MemberSignupRequest req = new MemberSignupRequest(
                    "test@example.com",
                    "홍길동",
                    "password123"
            );

            // when & then
            mockMvc.perform(post("/api/members")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.email").value("test@example.com"))
                    .andExpect(jsonPath("$.data.name").value("홍길동"));
        }

        @Test
        @DisplayName("회원가입 API - 이메일 중복")
        void signUp_whenEmailExists_thenFail() throws Exception {
            // given
            memberRepository.save(
                    Member.builder()
                            .email("test@example.com")
                            .name("이길동")
                            .passwordHash("ENC")
                            .build()
            );

            MemberSignupRequest req = new MemberSignupRequest(
                    "test@example.com",
                    "삼길동",
                    "password123"
            );

            // when & then
            mockMvc.perform(post("/api/members")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value(ErrorCode.EMAIL_ALREADY_EXISTS.code()))
                    .andExpect(jsonPath("$.message").value(ErrorCode.EMAIL_ALREADY_EXISTS.message()));
        }
    }

    @Nested
    @DisplayName("로그인 API")
    class LoginApiTests {

        @Test
        @DisplayName("로그인 API - 성공")
        void login_whenValidCredential_thenSuccess() throws Exception {
            // given
            String email = "login@test.com";
            String rawPassword = "password123";
            String name = "길동이";

            // 실제 애플리케이션의 PasswordEncoder와 동일하게 인코딩
            String encoded = passwordEncoder.encode(rawPassword);

            memberRepository.save(
                    Member.builder()
                            .email(email)
                            .name(name)
                            .passwordHash(encoded)
                            .build()
            );

            LoginRequest req = new LoginRequest(email, rawPassword);

            // when & then
            mockMvc.perform(post("/api/members/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.email").value(email))
                    .andExpect(jsonPath("$.data.name").value(name));
        }

        @Test
        @DisplayName("로그인 API - 실패 (비밀번호 불일치)")
        void login_whenPasswordMismatch_thenFail() throws Exception {
            // given
            String email = "login-fail@test.com";
            String correctPassword = "correctPw";
            String wrongPassword = "wrongPw";

            String encoded = passwordEncoder.encode(correctPassword);

            memberRepository.save(
                    Member.builder()
                            .email(email)
                            .name("실패유저")
                            .passwordHash(encoded)
                            .build()
            );

            LoginRequest req = new LoginRequest(email, wrongPassword);

            // when & then
            mockMvc.perform(post("/api/members/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isUnauthorized())
             .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_CREDENTIALS.code()))
                    .andExpect(jsonPath("$.message").value(ErrorCode.INVALID_CREDENTIALS.message()));
        }
    }

    @Nested
    @DisplayName("회원 조회 API")
    class GetMemberApiTests {

        @Test
        @DisplayName("회원 조회 API - 성공")
        void getMemberInfo_whenMemberExists_thenSuccess() throws Exception {
            // given
            Member saved = memberRepository.save(
                    Member.builder()
                            .email("test@test.com")
                            .name("유저일번")
                            .passwordHash("ENC")
                            .build()
            );

            // when & then
            mockMvc.perform(get("/api/members/{id}", saved.getId())
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(saved.getId()))
                    .andExpect(jsonPath("$.data.email").value("test@test.com"))
                    .andExpect(jsonPath("$.data.name").value("유저일번"));
        }

        @Test
        @DisplayName("회원 조회 API - 존재하지 않는 회원")
        void getMemberInfo_whenNotFound_thenFail() throws Exception {
            // given
            Long notExistId = 9999L;

            // when & then
            mockMvc.perform(get("/api/members/{id}", notExistId)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value(ErrorCode.MEMBER_NOT_FOUND.code()))
                    .andExpect(jsonPath("$.message").value(ErrorCode.MEMBER_NOT_FOUND.message()));
        }
    }
}