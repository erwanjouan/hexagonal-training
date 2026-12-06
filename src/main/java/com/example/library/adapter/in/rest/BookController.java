package com.example.library.adapter.in.rest;

import com.example.library.adapter.in.rest.dto.BookResponse;
import com.example.library.adapter.in.rest.dto.RegisterBookRequest;
import com.example.library.domain.model.BookId;
import com.example.library.domain.port.in.FindBooksUseCase;
import com.example.library.domain.port.in.RegisterBookCommand;
import com.example.library.domain.port.in.RegisterBookUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/books")
public class BookController {

    private final RegisterBookUseCase registerBookUseCase;
    private final FindBooksUseCase findBooksUseCase;

    public BookController(RegisterBookUseCase registerBookUseCase,
                          FindBooksUseCase findBooksUseCase) {
        this.registerBookUseCase = registerBookUseCase;
        this.findBooksUseCase = findBooksUseCase;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> registerBook(@RequestBody RegisterBookRequest request) {
        BookId id = registerBookUseCase.registerBook(
                new RegisterBookCommand(request.title(), request.author(), request.isbn()));
        return ResponseEntity
                .created(URI.create("/books/" + id.value()))
                .body(Map.of("id", id.value()));
    }

    @GetMapping
    public List<BookResponse> findBooks(@RequestParam(required = false) Boolean available) {
        if (Boolean.TRUE.equals(available)) {
            return findBooksUseCase.findAvailable().stream().map(BookResponse::from).toList();
        }
        return findBooksUseCase.findAll().stream().map(BookResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookResponse> findById(@PathVariable String id) {
        return findBooksUseCase.findById(new BookId(id))
                .map(BookResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
