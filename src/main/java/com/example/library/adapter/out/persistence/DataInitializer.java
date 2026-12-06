package com.example.library.adapter.out.persistence;

import com.example.library.domain.port.in.RegisterBookCommand;
import com.example.library.domain.port.in.RegisterBookUseCase;
import com.example.library.domain.port.in.RegisterMemberCommand;
import com.example.library.domain.port.in.RegisterMemberUseCase;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements ApplicationRunner {

    private final RegisterBookUseCase registerBookUseCase;
    private final RegisterMemberUseCase registerMemberUseCase;

    public DataInitializer(RegisterBookUseCase registerBookUseCase,
                           RegisterMemberUseCase registerMemberUseCase) {
        this.registerBookUseCase = registerBookUseCase;
        this.registerMemberUseCase = registerMemberUseCase;
    }

    @Override
    public void run(ApplicationArguments args) {
        registerBookUseCase.registerBook(new RegisterBookCommand(
                "Domain-Driven Design", "Eric Evans", "978-0321125217"));
        registerBookUseCase.registerBook(new RegisterBookCommand(
                "Implementing Domain-Driven Design", "Vaughn Vernon", "978-0321834577"));
        registerBookUseCase.registerBook(new RegisterBookCommand(
                "Clean Architecture", "Robert C. Martin", "978-0134494166"));
        registerBookUseCase.registerBook(new RegisterBookCommand(
                "Designing Data-Intensive Applications", "Martin Kleppmann", "978-1449373320"));

        registerMemberUseCase.registerMember(new RegisterMemberCommand("Alice Martin", "alice@example.com"));
        registerMemberUseCase.registerMember(new RegisterMemberCommand("Bob Dupont", "bob@example.com"));
    }
}
