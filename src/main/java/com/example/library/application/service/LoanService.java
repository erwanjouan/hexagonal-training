package com.example.library.application.service;

import com.example.library.domain.model.Book;
import com.example.library.domain.model.BookId;
import com.example.library.domain.model.DomainException;
import com.example.library.domain.model.Loan;
import com.example.library.domain.model.LoanId;
import com.example.library.domain.model.Member;
import com.example.library.domain.model.MemberId;
import com.example.library.domain.port.in.BorrowBookCommand;
import com.example.library.domain.port.in.BorrowBookUseCase;
import com.example.library.domain.port.in.FindLoansUseCase;
import com.example.library.domain.port.in.ReturnBookCommand;
import com.example.library.domain.port.in.ReturnBookUseCase;
import com.example.library.domain.port.out.BookRepository;
import com.example.library.domain.port.out.LoanRepository;
import com.example.library.domain.port.out.MemberRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LoanService implements BorrowBookUseCase, ReturnBookUseCase, FindLoansUseCase {

    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;

    public LoanService(BookRepository bookRepository,
                       MemberRepository memberRepository,
                       LoanRepository loanRepository) {
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
        this.loanRepository = loanRepository;
    }

    @Override
    public LoanId borrowBook(BorrowBookCommand command) {
        BookId bookId = new BookId(command.bookId());
        MemberId memberId = new MemberId(command.memberId());

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new DomainException("Book not found: " + command.bookId()));
        memberRepository.findById(memberId)
                .orElseThrow(() -> new DomainException("Member not found: " + command.memberId()));

        book.borrow();
        bookRepository.save(book);

        LoanId loanId = LoanId.generate();
        Loan loan = Loan.open(loanId, bookId, memberId);
        loanRepository.save(loan);

        return loanId;
    }

    @Override
    public void returnBook(ReturnBookCommand command) {
        LoanId loanId = new LoanId(command.loanId());

        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new DomainException("Loan not found: " + command.loanId()));

        loan.close();
        loanRepository.save(loan);

        Book book = bookRepository.findById(loan.getBookId())
                .orElseThrow(() -> new DomainException("Book not found for loan"));
        book.returnBook();
        bookRepository.save(book);
    }

    @Override
    public List<Loan> findByMember(MemberId memberId) {
        return loanRepository.findByMemberId(memberId);
    }

    @Override
    public List<Loan> findActiveByMember(MemberId memberId) {
        return loanRepository.findByMemberId(memberId).stream()
                .filter(Loan::isActive)
                .toList();
    }
}
