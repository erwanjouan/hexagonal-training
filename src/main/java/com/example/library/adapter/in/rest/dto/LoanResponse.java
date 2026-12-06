package com.example.library.adapter.in.rest.dto;

import com.example.library.domain.model.Loan;

import java.time.LocalDate;

public record LoanResponse(
        String id,
        String bookId,
        String memberId,
        LocalDate borrowedAt,
        LocalDate returnedAt,
        boolean active
) {
    public static LoanResponse from(Loan loan) {
        return new LoanResponse(
                loan.getId().value(),
                loan.getBookId().value(),
                loan.getMemberId().value(),
                loan.getBorrowedAt(),
                loan.getReturnedAt(),
                loan.isActive()
        );
    }
}
