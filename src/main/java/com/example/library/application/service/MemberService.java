package com.example.library.application.service;

import com.example.library.domain.model.Member;
import com.example.library.domain.model.MemberId;
import com.example.library.domain.port.in.RegisterMemberCommand;
import com.example.library.domain.port.in.RegisterMemberUseCase;
import com.example.library.domain.port.out.MemberRepository;
import org.springframework.stereotype.Service;

@Service
public class MemberService implements RegisterMemberUseCase {

    private final MemberRepository memberRepository;

    public MemberService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @Override
    public MemberId registerMember(RegisterMemberCommand command) {
        MemberId id = MemberId.generate();
        Member member = Member.register(id, command.name(), command.email());
        memberRepository.save(member);
        return id;
    }
}
