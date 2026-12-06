package com.example.library.adapter.out.persistence;

import com.example.library.domain.model.Member;
import com.example.library.domain.model.MemberId;
import com.example.library.domain.port.out.MemberRepository;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryMemberRepository implements MemberRepository {

    private final Map<String, Member> store = new ConcurrentHashMap<>();

    @Override
    public void save(Member member) {
        store.put(member.getId().value(), member);
    }

    @Override
    public Optional<Member> findById(MemberId id) {
        return Optional.ofNullable(store.get(id.value()));
    }
}
