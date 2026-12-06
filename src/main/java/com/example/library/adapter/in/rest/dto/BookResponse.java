package com.example.library.adapter.in.rest.dto;

import com.example.library.domain.model.Book;

public record BookResponse(String id, String title, String author, String isbn, boolean available) {
    public static BookResponse from(Book book) {
        return new BookResponse(
                book.getId().value(),
                book.getTitle(),
                book.getAuthor(),
                book.getIsbn(),
                book.isAvailable()
        );
    }
}
