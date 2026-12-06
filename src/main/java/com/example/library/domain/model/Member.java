package com.example.library.domain.model;

public class Member {

    private final MemberId id;
    private final String name;
    private final String email;

    private Member(MemberId id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    public static Member register(MemberId id, String name, String email) {
        if (name == null || name.isBlank())
            throw new DomainException("Member name is required");
        if (email == null || email.isBlank())
            throw new DomainException("Member email is required");
        return new Member(id, name, email);
    }

    public MemberId getId()  { return id; }
    public String getName()  { return name; }
    public String getEmail() { return email; }
}
