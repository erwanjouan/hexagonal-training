package com.example.library.application.service;

import com.example.library.domain.model.Book;
import com.example.library.domain.model.BookId;
import com.example.library.domain.model.DomainException;
import com.example.library.domain.port.in.FindBooksUseCase;
import com.example.library.domain.port.in.RegisterBookCommand;
import com.example.library.domain.port.in.RegisterBookUseCase;
import com.example.library.domain.port.out.BookRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class BookService implements RegisterBookUseCase, FindBooksUseCase {

    private final BookRepository bookRepository;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    @Override
    public BookId registerBook(RegisterBookCommand command) {
        BookId id = BookId.generate();
        Book book = Book.register(id, command.title(), command.author(), command.isbn());
        bookRepository.save(book);
        return id;
    }

    @Override
    public List<Book> findAll() {
        return bookRepository.findAll();
    }

    @Override
    public Optional<Book> findById(BookId id) {
        return bookRepository.findById(id);
    }

    @Override
    public List<Book> findAvailable() {
        return bookRepository.findAvailable();
    }
}
