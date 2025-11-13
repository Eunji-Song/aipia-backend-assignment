package com.aipia.assignment.member.repository;

import com.aipia.assignment.member.domain.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    // 이메일 중복 체크
    boolean existsByEmail(String email);

    // 이메일 조회
    Optional<Member> findByEmail(String email);
}