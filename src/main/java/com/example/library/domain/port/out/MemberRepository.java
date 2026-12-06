package com.example.library.domain.port.out;

import com.example.library.domain.model.Member;
import com.example.library.domain.model.MemberId;

import java.util.Optional;

public interface MemberRepository {
    void save(Member member);
    Optional<Member> findById(MemberId id);
}
