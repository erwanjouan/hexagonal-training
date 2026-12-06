package com.example.library.adapter.out.persistence;

import com.example.library.domain.model.Book;
import com.example.library.domain.model.BookId;
import com.example.library.domain.port.out.BookRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryBookRepository implements BookRepository {

    private final Map<String, Book> store = new ConcurrentHashMap<>();

    @Override
    public void save(Book book) {
        store.put(book.getId().value(), book);
    }

    @Override
    public Optional<Book> findById(BookId id) {
        return Optional.ofNullable(store.get(id.value()));
    }

    @Override
    public List<Book> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<Book> findAvailable() {
        return store.values().stream()
                .filter(Book::isAvailable)
                .toList();
    }
}
