package com.example.library.adapter.in.rest;

import com.example.library.adapter.in.rest.dto.BorrowBookRequest;
import com.example.library.adapter.in.rest.dto.LoanResponse;
import com.example.library.domain.model.LoanId;
import com.example.library.domain.model.MemberId;
import com.example.library.domain.port.in.BorrowBookCommand;
import com.example.library.domain.port.in.BorrowBookUseCase;
import com.example.library.domain.port.in.FindLoansUseCase;
import com.example.library.domain.port.in.ReturnBookCommand;
import com.example.library.domain.port.in.ReturnBookUseCase;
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
@RequestMapping("/loans")
public class LoanController {

    private final BorrowBookUseCase borrowBookUseCase;
    private final ReturnBookUseCase returnBookUseCase;
    private final FindLoansUseCase findLoansUseCase;

    public LoanController(BorrowBookUseCase borrowBookUseCase,
                          ReturnBookUseCase returnBookUseCase,
                          FindLoansUseCase findLoansUseCase) {
        this.borrowBookUseCase = borrowBookUseCase;
        this.returnBookUseCase = returnBookUseCase;
        this.findLoansUseCase = findLoansUseCase;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> borrowBook(@RequestBody BorrowBookRequest request) {
        LoanId id = borrowBookUseCase.borrowBook(
                new BorrowBookCommand(request.bookId(), request.memberId()));
        return ResponseEntity
                .created(URI.create("/loans/" + id.value()))
                .body(Map.of("id", id.value()));
    }

    @PostMapping("/{loanId}/return")
    public ResponseEntity<Void> returnBook(@PathVariable String loanId) {
        returnBookUseCase.returnBook(new ReturnBookCommand(loanId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public List<LoanResponse> findLoans(@RequestParam String memberId,
                                        @RequestParam(required = false) Boolean active) {
        MemberId id = new MemberId(memberId);
        if (Boolean.TRUE.equals(active)) {
            return findLoansUseCase.findActiveByMember(id).stream().map(LoanResponse::from).toList();
        }
        return findLoansUseCase.findByMember(id).stream().map(LoanResponse::from).toList();
    }
}
