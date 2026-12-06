package com.example.library.domain.model;

public class Book {

    private final BookId id;
    private final String title;
    private final String author;
    private final String isbn;
    private boolean available;

    private Book(BookId id, String title, String author, String isbn) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.available = true;
    }

    public static Book register(BookId id, String title, String author, String isbn) {
        if (title == null || title.isBlank())
            throw new DomainException("Title is required");
        if (author == null || author.isBlank())
            throw new DomainException("Author is required");
        if (isbn == null || isbn.isBlank())
            throw new DomainException("ISBN is required");
        return new Book(id, title, author, isbn);
    }

    public void borrow() {
        if (!available)
            throw new DomainException("Book '" + title + "' is not available for borrowing");
        available = false;
    }

    public void returnBook() {
        if (available)
            throw new DomainException("Book '" + title + "' is already available");
        available = true;
    }

    public BookId getId()      { return id; }
    public String getTitle()   { return title; }
    public String getAuthor()  { return author; }
    public String getIsbn()    { return isbn; }
    public boolean isAvailable() { return available; }
}
