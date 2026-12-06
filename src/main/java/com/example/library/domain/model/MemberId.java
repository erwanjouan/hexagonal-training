package com.example.library.domain.model;

import java.util.UUID;

public record MemberId(String value) {
    public MemberId {
        if (value == null || value.isBlank())
            throw new DomainException("MemberId cannot be blank");
    }

    public static MemberId generate() {
        return new MemberId(UUID.randomUUID().toString());
    }
}
