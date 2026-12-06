package com.example.library.domain.port.in;

public record BorrowBookCommand(String bookId, String memberId) {}
