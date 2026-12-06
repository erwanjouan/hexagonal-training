package com.example.library.domain.model;

import java.time.LocalDate;

public class Loan {

    private final LoanId id;
    private final BookId bookId;
    private final MemberId memberId;
    private final LocalDate borrowedAt;
    private LocalDate returnedAt;

    private Loan(LoanId id, BookId bookId, MemberId memberId, LocalDate borrowedAt) {
        this.id = id;
        this.bookId = bookId;
        this.memberId = memberId;
        this.borrowedAt = borrowedAt;
    }

    public static Loan open(LoanId id, BookId bookId, MemberId memberId) {
        return new Loan(id, bookId, memberId, LocalDate.now());
    }

    public void close() {
        if (returnedAt != null)
            throw new DomainException("Loan is already closed");
        returnedAt = LocalDate.now();
    }

    public boolean isActive() {
        return returnedAt == null;
    }

    public LoanId getId()          { return id; }
    public BookId getBookId()      { return bookId; }
    public MemberId getMemberId()  { return memberId; }
    public LocalDate getBorrowedAt()  { return borrowedAt; }
    public LocalDate getReturnedAt()  { return returnedAt; }
}
