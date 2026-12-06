package com.example.library.adapter.in.rest;

import com.example.library.adapter.in.rest.dto.RegisterMemberRequest;
import com.example.library.domain.model.MemberId;
import com.example.library.domain.port.in.RegisterMemberCommand;
import com.example.library.domain.port.in.RegisterMemberUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping("/members")
public class MemberController {

    private final RegisterMemberUseCase registerMemberUseCase;

    public MemberController(RegisterMemberUseCase registerMemberUseCase) {
        this.registerMemberUseCase = registerMemberUseCase;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> registerMember(@RequestBody RegisterMemberRequest request) {
        MemberId id = registerMemberUseCase.registerMember(
                new RegisterMemberCommand(request.name(), request.email()));
        return ResponseEntity
                .created(URI.create("/members/" + id.value()))
                .body(Map.of("id", id.value()));
    }
}
