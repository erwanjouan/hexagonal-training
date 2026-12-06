package com.example.library.domain.port.in;

import com.example.library.domain.model.Book;
import com.example.library.domain.model.BookId;

import java.util.List;
import java.util.Optional;

public interface FindBooksUseCase {
    List<Book> findAll();
    Optional<Book> findById(BookId id);
    List<Book> findAvailable();
}
