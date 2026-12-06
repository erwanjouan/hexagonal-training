# Hexagonal Architecture Training — Minimalist Library

A **hands-on reference project** for learning Hexagonal Architecture (also known
as Ports & Adapters) through a concrete, runnable Spring Boot application.

The domain is a small book-lending library: members register, books are added to
the catalogue, and members borrow and return books. That scope is intentionally
narrow so you can focus entirely on the *architecture*, not on business complexity.

---

## Table of Contents

1. [How to run](#how-to-run)
2. [Project map](#project-map)
3. [What problem does Hexagonal Architecture solve?](#what-problem-does-hexagonal-architecture-solve)
4. [The three zones](#the-three-zones)
   - [Domain — the innermost ring](#domain--the-innermost-ring)
   - [Application — use cases](#application--use-cases)
   - [Adapters — the outside world](#adapters--the-outside-world)
5. [Ports in detail](#ports-in-detail)
   - [Inbound ports — driving the application](#inbound-ports--driving-the-application)
   - [Outbound ports — driven by the application](#outbound-ports--driven-by-the-application)
6. [Adapters in detail](#adapters-in-detail)
   - [Inbound adapters — REST controllers](#inbound-adapters--rest-controllers)
   - [Outbound adapters — in-memory repositories](#outbound-adapters--in-memory-repositories)
7. [The full request lifecycle](#the-full-request-lifecycle)
8. [The dependency rule](#the-dependency-rule)
9. [API reference](#api-reference)
10. [What is simplified vs. production](#what-is-simplified-vs-production)
11. [Suggested reading order](#suggested-reading-order)
12. [Further reading](#further-reading)

---

## How to run

**Prerequisites:** Java 21+, Maven 3.8+

```bash
mvn spring-boot:run
```

The app starts on **http://localhost:8080**.  
Four books and two members are seeded automatically at startup.

Quick smoke-test via curl:

```bash
# List all books (four seeded at startup)
curl http://localhost:8080/books

# Keep the id of "Domain-Driven Design" from the response above, then register a new member
MEMBER_ID=$(curl -s -X POST http://localhost:8080/members \
  -H "Content-Type: application/json" \
  -d '{"name":"Alice Martin","email":"alice@example.com"}' | grep -o '"id":"[^"]*"' | cut -d'"' -f4)

# Borrow a book — replace <bookId> with a real id from /books
LOAN_ID=$(curl -s -X POST http://localhost:8080/loans \
  -H "Content-Type: application/json" \
  -d "{\"bookId\":\"<bookId>\",\"memberId\":\"$MEMBER_ID\"}" | grep -o '"id":"[^"]*"' | cut -d'"' -f4)

# Confirm the book is no longer available
curl http://localhost:8080/books/<bookId>

# Return the book
curl -X POST http://localhost:8080/loans/$LOAN_ID/return
```

---

## Project map

```
src/main/java/com/example/library/
│
├── domain/                                 ★ The hexagon — zero framework imports
│   ├── model/
│   │   ├── Book.java                       Aggregate: title, author, isbn, available
│   │   ├── BookId.java                     Value Object (record)
│   │   ├── Member.java                     Aggregate: name, email
│   │   ├── MemberId.java                   Value Object (record)
│   │   ├── Loan.java                       Aggregate: bookId, memberId, dates
│   │   ├── LoanId.java                     Value Object (record)
│   │   └── DomainException.java            Business-rule violations
│   └── port/
│       ├── in/                             Inbound ports — use case interfaces
│       │   ├── RegisterBookUseCase.java
│       │   ├── RegisterBookCommand.java
│       │   ├── FindBooksUseCase.java
│       │   ├── RegisterMemberUseCase.java
│       │   ├── RegisterMemberCommand.java
│       │   ├── BorrowBookUseCase.java
│       │   ├── BorrowBookCommand.java
│       │   ├── ReturnBookUseCase.java
│       │   ├── ReturnBookCommand.java
│       │   └── FindLoansUseCase.java
│       └── out/                            Outbound ports — repository interfaces
│           ├── BookRepository.java
│           ├── MemberRepository.java
│           └── LoanRepository.java
│
├── application/
│   └── service/                            Use-case implementations (the application core)
│       ├── BookService.java                implements RegisterBookUseCase, FindBooksUseCase
│       ├── MemberService.java              implements RegisterMemberUseCase
│       └── LoanService.java                implements BorrowBookUseCase, ReturnBookUseCase, FindLoansUseCase
│
└── adapter/
    ├── in/
    │   └── rest/                           Inbound adapters — HTTP entry points
    │       ├── BookController.java
    │       ├── MemberController.java
    │       ├── LoanController.java
    │       ├── GlobalExceptionHandler.java
    │       └── dto/                        HTTP-layer data shapes (not domain objects)
    │           ├── RegisterBookRequest.java
    │           ├── BookResponse.java
    │           ├── RegisterMemberRequest.java
    │           ├── BorrowBookRequest.java
    │           └── LoanResponse.java
    └── out/
        └── persistence/                    Outbound adapters — in-memory stores
            ├── InMemoryBookRepository.java  implements BookRepository
            ├── InMemoryMemberRepository.java
            ├── InMemoryLoanRepository.java
            └── DataInitializer.java         Seed data at startup
```

---

## What problem does Hexagonal Architecture solve?

Traditional layered applications (Controller → Service → Repository) leak
technology concerns into business logic. Services import JPA annotations, depend
on `HttpServletRequest`, or reference specific database query methods. When you
need to change the database, add a message queue, or write unit tests without
starting Spring, the coupling makes it painful.

Hexagonal Architecture — proposed by Alistair Cockburn — solves this by making
one rule absolute:

> **Business logic must not depend on delivery mechanism or infrastructure.**

The application core (the hexagon) knows nothing about HTTP, JPA, or any external
system. It expresses its needs through *interfaces* called **ports**. Code outside
the hexagon (adapters) implements those interfaces using whatever technology is
appropriate.

The result: you can test every business rule without starting the web server,
swap the database by writing a new adapter, add a Kafka consumer as a second
inbound adapter alongside REST — all without touching a single line of domain
or application code.

---

## The three zones

### Domain — the innermost ring

The `domain/` package is the heart of the application. It contains aggregates,
value objects, and the port *interfaces*. It has **no imports from Spring, JPA, or
any external library**. Open any file in `domain/model/` and you will find plain
Java with no annotations.

This is the deliberate constraint that makes everything else possible. Because the
domain has no external dependencies, it can be compiled and tested in complete
isolation.

**Aggregates** enforce business rules through controlled mutations:

[`Book`](src/main/java/com/example/library/domain/model/Book.java) — the central
aggregate. Its private constructor means the only way to create a valid `Book` is
through the factory method `Book.register()`, which rejects blank titles, authors,
or ISBNs. The two mutation methods, `borrow()` and `returnBook()`, enforce state
consistency:

```java
public void borrow() {
    if (!available)
        throw new DomainException("Book '" + title + "' is not available for borrowing");
    available = false;
}
```

There is no `setAvailable(false)`. The state transition is named after the
*business operation*, not the data change. A `DomainException` describes the
violated rule in business terms.

[`Loan`](src/main/java/com/example/library/domain/model/Loan.java) tracks a
borrowing. It records which book, which member, and when. Its `close()` method
rejects double-returns and stamps the `returnedAt` date.

**Value Objects** are identity-free wrappers that give semantic meaning to raw
strings and prevent accidental mixing of IDs:

| Class | Why it is a Value Object |
|---|---|
| [`BookId`](src/main/java/com/example/library/domain/model/BookId.java) | Two `BookId`s with the same string are the same book identifier. |
| [`MemberId`](src/main/java/com/example/library/domain/model/MemberId.java) | Same pattern — prevents passing a member ID where a book ID is expected. |
| [`LoanId`](src/main/java/com/example/library/domain/model/LoanId.java) | Tracks a specific lending transaction. |

All three are Java `record`s. Because records implement `equals()` and
`hashCode()` on their components automatically, two value objects with the same
UUID string compare as equal.

---

### Application — use cases

The `application/service/` package contains the **application services**: classes
that implement the inbound port interfaces and orchestrate the domain.

An application service:
1. Receives a command or query from an inbound port call.
2. Translates raw strings into domain value objects.
3. Loads aggregates from the outbound port (repository).
4. Calls domain methods — the business rules live here, not in the service.
5. Saves the modified aggregate back through the outbound port.

[`LoanService`](src/main/java/com/example/library/application/service/LoanService.java)
is the most instructive example. It implements three inbound ports:

```java
@Service
public class LoanService implements BorrowBookUseCase, ReturnBookUseCase, FindLoansUseCase {
    // Injected via outbound port interfaces — no concrete class mentioned
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;
    ...
}
```

Notice that `LoanService` does not know about `InMemoryBookRepository`. It
declares a dependency on the *port* `BookRepository`. Spring resolves that to
`InMemoryBookRepository` at startup. If you replace the in-memory store with a
PostgreSQL adapter, `LoanService` requires zero changes.

The `@Service` annotation is acceptable here — application services orchestrate
use cases and may legitimately be managed by a framework container. The domain
objects themselves remain annotation-free.

---

### Adapters — the outside world

Adapters live in `adapter/` and form two groups: inbound and outbound.

An **adapter** knows about both the port interface it adapts and the external
technology it bridges. It is the only place where technology-specific code lives.

---

## Ports in detail

### Inbound ports — driving the application

An **inbound port** (also called a *driving port* or *primary port*) is a
use-case interface defined inside the domain. It describes *what the application
can do* in domain language.

```
Inbound adapter → Inbound port → Application service
(REST, CLI, test)   (interface)    (implementation)
```

Each operation gets its own interface and command record:

| Interface | Command | Meaning |
|---|---|---|
| [`RegisterBookUseCase`](src/main/java/com/example/library/domain/port/in/RegisterBookUseCase.java) | [`RegisterBookCommand`](src/main/java/com/example/library/domain/port/in/RegisterBookCommand.java) | Add a book to the catalogue |
| [`FindBooksUseCase`](src/main/java/com/example/library/domain/port/in/FindBooksUseCase.java) | — | Query books by various criteria |
| [`RegisterMemberUseCase`](src/main/java/com/example/library/domain/port/in/RegisterMemberUseCase.java) | [`RegisterMemberCommand`](src/main/java/com/example/library/domain/port/in/RegisterMemberCommand.java) | Enrol a new library member |
| [`BorrowBookUseCase`](src/main/java/com/example/library/domain/port/in/BorrowBookUseCase.java) | [`BorrowBookCommand`](src/main/java/com/example/library/domain/port/in/BorrowBookCommand.java) | Lend a book to a member |
| [`ReturnBookUseCase`](src/main/java/com/example/library/domain/port/in/ReturnBookUseCase.java) | [`ReturnBookCommand`](src/main/java/com/example/library/domain/port/in/ReturnBookCommand.java) | Mark a loan as returned |
| [`FindLoansUseCase`](src/main/java/com/example/library/domain/port/in/FindLoansUseCase.java) | — | Query a member's loan history |

**Why separate interface files instead of a single service interface?**  
Each use case is independently testable and independently implementable. A REST
controller that only borrows books imports only `BorrowBookUseCase` — it cannot
accidentally call `returnBook()`. Interfaces segregate intent.

**Commands** are immutable records that carry exactly the data needed for one
operation:

```java
public record BorrowBookCommand(String bookId, String memberId) {}
```

They are defined alongside their interface in `domain/port/in/`, not in the
adapter. This matters: the adapter translates HTTP request bodies into commands
using domain vocabulary. The command is *domain language*, not HTTP language.

---

### Outbound ports — driven by the application

An **outbound port** (also called a *driven port* or *secondary port*) is an
interface that the application core defines to express its needs to external
systems — typically storage or messaging.

```
Application service → Outbound port → Outbound adapter
                       (interface)    (InMemory, JPA, Kafka…)
```

The outbound port interfaces live in `domain/port/out/`. They use only domain
types in their signatures:

```java
// BookRepository.java  — only domain types, no Spring/JPA
public interface BookRepository {
    void save(Book book);
    Optional<Book> findById(BookId id);
    List<Book> findAll();
    List<Book> findAvailable();
}
```

The domain declares *what it needs* (find a book by its ID) but says nothing about
*how* it is stored. The concrete technology — `ConcurrentHashMap`, JPA, Redis,
a file — is entirely the adapter's concern.

---

## Adapters in detail

### Inbound adapters — REST controllers

The REST controllers in
[`adapter/in/rest/`](src/main/java/com/example/library/adapter/in/rest/)
are thin translators. Each controller:

1. Receives an HTTP request and deserialises the body into a DTO (`RegisterBookRequest`, etc.).
2. Constructs the appropriate command record using domain language.
3. Calls the inbound port interface (never the service class directly).
4. Maps the result to an HTTP response.

[`BookController`](src/main/java/com/example/library/adapter/in/rest/BookController.java)
demonstrates this:

```java
@PostMapping
public ResponseEntity<Map<String, String>> registerBook(@RequestBody RegisterBookRequest request) {
    BookId id = registerBookUseCase.registerBook(
            new RegisterBookCommand(request.title(), request.author(), request.isbn()));
    return ResponseEntity
            .created(URI.create("/books/" + id.value()))
            .body(Map.of("id", id.value()));
}
```

The controller knows about HTTP (status codes, URIs, `ResponseEntity`). It does
not know how a book is stored. That concern belongs to the outbound adapter.

[`GlobalExceptionHandler`](src/main/java/com/example/library/adapter/in/rest/GlobalExceptionHandler.java)
converts `DomainException`s into HTTP 422 responses. This is the boundary where
domain language (a violated business rule) is translated into HTTP language (a
status code with an error body). The domain class itself has no knowledge of HTTP.

**DTOs vs domain objects**  
The `dto/` sub-package contains request and response records that belong to the
HTTP adapter, not the domain. `BookResponse` has the same fields as `Book` but
serves a different purpose: it is shaped for the JSON consumer. If the API needs
to add a `hypermediaLinks` field, only `BookResponse` changes. The domain `Book`
is unaffected.

---

### Outbound adapters — in-memory repositories

The adapters in
[`adapter/out/persistence/`](src/main/java/com/example/library/adapter/out/persistence/)
implement the outbound port interfaces using plain Java `ConcurrentHashMap`s:

```java
@Repository
public class InMemoryBookRepository implements BookRepository {
    private final Map<String, Book> store = new ConcurrentHashMap<>();

    @Override
    public void save(Book book) { store.put(book.getId().value(), book); }

    @Override
    public Optional<Book> findById(BookId id) {
        return Optional.ofNullable(store.get(id.value()));
    }
    ...
}
```

The `@Repository` annotation tells Spring to manage this bean. Spring then injects
it wherever `BookRepository` is required (i.e., into `BookService` and
`LoanService`).

The key insight: **swapping the storage engine requires writing one new class**.
To persist books in a PostgreSQL database, you write a `JpaBookRepository` that
implements `BookRepository` using Spring Data JPA, annotate it `@Repository
@Primary`, and delete `InMemoryBookRepository`. Every line of domain and
application code remains byte-for-byte identical.

[`DataInitializer`](src/main/java/com/example/library/adapter/out/persistence/DataInitializer.java)
seeds four books and two members at startup. It calls the inbound port interfaces
(`RegisterBookUseCase`, `RegisterMemberUseCase`) — not the repositories directly.
This is correct: even seed data should flow through the application core so that
invariants are enforced and IDs are generated consistently.

---

## The full request lifecycle

### Write path: borrowing a book

```
POST /loans  {"bookId":"…","memberId":"…"}
        │
        ▼
LoanController.borrowBook()               ← adapter/in: HTTP → command
  └─ BorrowBookCommand(bookId, memberId)
        │
        ▼
BorrowBookUseCase.borrowBook()            ← inbound port (interface call)
        │
        ▼
LoanService.borrowBook()                  ← application: orchestration
  1. new BookId(command.bookId())         ← raw string → Value Object
  2. bookRepository.findById(bookId)      ← outbound port call
  3. memberRepository.findById(memberId)
  4. book.borrow()                        ← domain enforces the invariant
  5. bookRepository.save(book)
  6. Loan.open(loanId, bookId, memberId)  ← domain factory method
  7. loanRepository.save(loan)
        │
        ▼
InMemoryBookRepository / InMemoryLoanRepository  ← adapter/out: ConcurrentHashMap
        │
        ▼
ResponseEntity 201 Created  {"id":"<loanId>"}
```

### Read path: listing available books

```
GET /books?available=true
        │
        ▼
BookController.findBooks(available=true)  ← adapter/in
        │
        ▼
FindBooksUseCase.findAvailable()          ← inbound port
        │
        ▼
BookService.findAvailable()               ← application
        │
        ▼
BookRepository.findAvailable()            ← outbound port
        │
        ▼
InMemoryBookRepository                    ← adapter/out: filters the map
        │
        ▼
List<Book> → List<BookResponse>           ← domain objects mapped to DTOs in the adapter
        │
        ▼
JSON array
```

Notice that the domain object (`Book`) never leaves the hexagon as-is. The adapter
converts it to a `BookResponse` DTO before serialising to JSON. This decoupling
means you can add fields to `Book` for domain reasons without changing the API
contract.

---

## The dependency rule

The core constraint of Hexagonal Architecture can be stated as a single
dependency rule:

> **Source code dependencies must point inward. Nothing inside the hexagon
> references anything outside it.**

```
┌─────────────────────────────────────────────────────────┐
│  Adapters (outer ring)                                   │
│  ┌──────────────────────────────────────────────────┐   │
│  │  Application services (middle ring)              │   │
│  │  ┌────────────────────────────────────────────┐  │   │
│  │  │  Domain — model + ports (innermost ring)   │  │   │
│  │  └────────────────────────────────────────────┘  │   │
│  └──────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────┘

Dependency direction:  Adapters → Application → Domain
                       (never the reverse)
```

Violations of this rule are easy to spot: any `import` statement in `domain/`
that references a class outside `domain/` is a violation. Run a quick check on
this project:

```bash
grep -r "^import" src/main/java/com/example/library/domain/ | grep -v "^.*library.domain"
```

The output should be empty — only `java.util.*`, `java.time.*`, and classes
within `library.domain` itself are imported.

---

## API reference

### Books

| Method | Path | Body | Description |
|--------|------|------|-------------|
| `POST` | `/books` | `{"title":"…","author":"…","isbn":"…"}` | Register a book |
| `GET`  | `/books` | — | List all books |
| `GET`  | `/books?available=true` | — | List only available books |
| `GET`  | `/books/{id}` | — | Get a single book |

### Members

| Method | Path | Body | Description |
|--------|------|------|-------------|
| `POST` | `/members` | `{"name":"…","email":"…"}` | Register a member |

### Loans

| Method | Path | Body | Description |
|--------|------|------|-------------|
| `POST` | `/loans` | `{"bookId":"…","memberId":"…"}` | Borrow a book |
| `POST` | `/loans/{id}/return` | — | Return a borrowed book |
| `GET`  | `/loans?memberId={id}` | — | All loans for a member |
| `GET`  | `/loans?memberId={id}&active=true` | — | Active (unreturned) loans only |

**Error responses** use HTTP 422 with a JSON body:
```json
{"error": "Book 'Domain-Driven Design' is not available for borrowing"}
```

---

## What is simplified vs. production

### No persistence beyond the process lifetime

The in-memory `ConcurrentHashMap` stores are wiped when the process stops. All
data is seeded fresh at startup by `DataInitializer`.

Production alternative: replace `InMemoryBookRepository` with a JPA adapter
backed by PostgreSQL, or a document store. The application core requires zero
changes.

### No transaction management

Borrowing a book involves two writes: updating the book's `available` flag and
creating a `Loan` record. If the second write fails, the book remains marked as
unavailable. In production, both writes should be wrapped in a single database
transaction (`@Transactional` on the service method).

### No authentication or authorisation

Member identity is a plain UUID string. There is no JWT, session, or role check.

### No input validation layer

Commands are accepted and immediately dispatched to the application service.
Domain invariants are checked inside aggregates (which throw `DomainException`),
but no Bean Validation annotations (`@NotNull`, `@Size`) are applied to the
request DTOs. A production system would validate HTTP request bodies before they
reach the application core.

### Domain events are absent

This project has no event-publishing mechanism. A richer version would have
aggregates raise domain events (e.g. `BookBorrowedEvent`, `BookReturnedEvent`)
so that other parts of the system can react — sending notification emails,
updating statistics — without coupling them to the loan service.

### No optimistic locking

Two concurrent requests to borrow the same book could both pass the
`isAvailable()` check before either saves. A `version` field (or a CAS operation
on the in-memory store) would prevent this race.

---

## Suggested reading order

Work through the code in this order to build a complete mental model:

1. [`DomainException`](src/main/java/com/example/library/domain/model/DomainException.java) —
   the simplest file. Establishes the convention for business-rule violations.
2. [`BookId`](src/main/java/com/example/library/domain/model/BookId.java) —
   a Value Object. See why wrapping a `String` in a `record` is worthwhile.
3. [`Book`](src/main/java/com/example/library/domain/model/Book.java) —
   the central aggregate. Notice the private constructor, factory method, and named
   state transitions. No Spring annotations anywhere.
4. [`Loan`](src/main/java/com/example/library/domain/model/Loan.java) —
   a second aggregate with a lifecycle (open → closed).
5. [`BookRepository`](src/main/java/com/example/library/domain/port/out/BookRepository.java) —
   an outbound port. Four lines. Pure Java interface. The domain declares what it
   needs; it does not say how.
6. [`BorrowBookUseCase`](src/main/java/com/example/library/domain/port/in/BorrowBookUseCase.java) +
   [`BorrowBookCommand`](src/main/java/com/example/library/domain/port/in/BorrowBookCommand.java) —
   an inbound port. Two files, almost no code. This is the boundary the adapter
   must call through.
7. [`LoanService`](src/main/java/com/example/library/application/service/LoanService.java) —
   the application core. Implements three inbound ports using three outbound ports.
   See how it depends only on interfaces, never on concrete adapters.
8. [`InMemoryBookRepository`](src/main/java/com/example/library/adapter/out/persistence/InMemoryBookRepository.java) —
   the outbound adapter. A `ConcurrentHashMap` behind `BookRepository`. Understand
   that this is the *only* class you would replace to add a real database.
9. [`BookController`](src/main/java/com/example/library/adapter/in/rest/BookController.java) —
   the inbound adapter. Notice it injects `RegisterBookUseCase` and
   `FindBooksUseCase` (interfaces), not `BookService`. HTTP concerns stay here;
   domain concerns stay in the hexagon.
10. [`GlobalExceptionHandler`](src/main/java/com/example/library/adapter/in/rest/GlobalExceptionHandler.java) —
    the boundary between domain language and HTTP language. This is the correct
    place to map `DomainException` to a 422 status.

---

## Further reading

**Books:**
- *Domain-Driven Design* — Eric Evans (foundational; the domain model in this project follows its vocabulary)
- *Implementing Domain-Driven Design* — Vaughn Vernon (more practical; Chapter 4 covers Ports & Adapters in depth)
- *Get Your Hands Dirty on Clean Architecture* — Tom Hombergs (short, focused entirely on Hexagonal Architecture in Spring Boot)
- *Clean Architecture* — Robert C. Martin (broader treatment of the same dependency inversion principle)

**Articles and talks:**
- Alistair Cockburn — [Hexagonal Architecture](https://alistair.cockburn.us/hexagonal-architecture/) (the original 2005 article)
- Tom Hombergs — [Hexagonal Architecture with Java and Spring](https://reflectoring.io/spring-hexagonal/) (practical guide)
- Martin Fowler — [Inversion of Control Containers and the Dependency Injection pattern](https://martinfowler.com/articles/injection.html)

**Next steps with this codebase:**
- Replace `InMemoryBookRepository` with a JPA adapter backed by H2. No other file should need to change.
- Add `@Transactional` to `LoanService.borrowBook()` once a real database is in place.
- Add domain events: have `Book.borrow()` register a `BookBorrowedEvent`, publish it in `LoanService`, and write a listener that logs or emails a notification.
- Write unit tests for the domain model — no Spring context, no database, just plain JUnit. This is the main payoff of keeping the domain framework-free.
- Add a second inbound adapter: a CLI runner or a scheduled job that calls `BorrowBookUseCase` directly — without touching any HTTP code.
# hexagonal-training
