package com.example.library.adapter.out.persistence;

import com.example.library.domain.model.Loan;
import com.example.library.domain.model.LoanId;
import com.example.library.domain.model.MemberId;
import com.example.library.domain.port.out.LoanRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryLoanRepository implements LoanRepository {

    private final Map<String, Loan> store = new ConcurrentHashMap<>();

    @Override
    public void save(Loan loan) {
        store.put(loan.getId().value(), loan);
    }

    @Override
    public Optional<Loan> findById(LoanId id) {
        return Optional.ofNullable(store.get(id.value()));
    }

    @Override
    public List<Loan> findByMemberId(MemberId memberId) {
        return store.values().stream()
                .filter(loan -> loan.getMemberId().equals(memberId))
                .toList();
    }
}
