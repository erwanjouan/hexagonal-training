package com.example.library.domain.port.out;

import com.example.library.domain.model.Book;
import com.example.library.domain.model.BookId;

import java.util.List;
import java.util.Optional;

public interface BookRepository {
    void save(Book book);
    Optional<Book> findById(BookId id);
    List<Book> findAll();
    List<Book> findAvailable();
}
