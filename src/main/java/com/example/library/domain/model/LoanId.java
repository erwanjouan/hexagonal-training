package com.example.library.domain.model;

import java.util.UUID;

public record LoanId(String value) {
    public LoanId {
        if (value == null || value.isBlank())
            throw new DomainException("LoanId cannot be blank");
    }

    public static LoanId generate() {
        return new LoanId(UUID.randomUUID().toString());
    }
}
