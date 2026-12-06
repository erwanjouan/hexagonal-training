package com.example.library.domain.port.in;

import com.example.library.domain.model.Loan;
import com.example.library.domain.model.MemberId;

import java.util.List;

public interface FindLoansUseCase {
    List<Loan> findByMember(MemberId memberId);
    List<Loan> findActiveByMember(MemberId memberId);
}
