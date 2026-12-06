package com.example.library.domain.port.in;

import com.example.library.domain.model.MemberId;

public interface RegisterMemberUseCase {
    MemberId registerMember(RegisterMemberCommand command);
}
