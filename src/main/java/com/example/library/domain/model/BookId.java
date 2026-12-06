package com.example.library.domain.model;

import java.util.UUID;

public record BookId(String value) {
    public BookId {
        if (value == null || value.isBlank())
            throw new DomainException("BookId cannot be blank");
    }

    public static BookId generate() {
        return new BookId(UUID.randomUUID().toString());
    }
}
