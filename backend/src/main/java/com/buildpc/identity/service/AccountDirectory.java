package com.buildpc.identity.service;

import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AccountDirectory implements ActorDirectory {

    private final AppUserRepository users;

    @Override
    public String email(long userId) {
        return users.findById(userId).map(AppUser::getEmail).orElseThrow();
    }

    @Override
    public String name(long userId) {
        return users.findById(userId).map(AppUser::getFullName).orElseThrow();
    }
}
