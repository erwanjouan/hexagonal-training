package com.example.library.domain.port.out;

import com.example.library.domain.model.Loan;
import com.example.library.domain.model.LoanId;
import com.example.library.domain.model.MemberId;

import java.util.List;
import java.util.Optional;

public interface LoanRepository {
    void save(Loan loan);
    Optional<Loan> findById(LoanId id);
    List<Loan> findByMemberId(MemberId memberId);
}
