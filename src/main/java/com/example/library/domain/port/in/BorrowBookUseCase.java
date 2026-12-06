package com.example.library.domain.port.in;

import com.example.library.domain.model.LoanId;

public interface BorrowBookUseCase {
    LoanId borrowBook(BorrowBookCommand command);
}
