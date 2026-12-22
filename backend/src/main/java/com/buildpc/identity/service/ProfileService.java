package com.buildpc.identity.service;

import com.buildpc.identity.dto.ProfileResponse;
import com.buildpc.identity.dto.UpdateProfileRequest;
import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final AppUserRepository users;

    @Transactional(readOnly = true)
    public ProfileResponse get(long userId) {
        return toResponse(users.findById(userId).orElseThrow(AccountNotFoundException::new));
    }

    @Transactional
    public ProfileResponse update(long userId, UpdateProfileRequest request) {
        // Why: saving writes every column, so an unlocked copy could undo a password reset.
        var user = users.lockById(userId).orElseThrow(AccountNotFoundException::new);
        user.changeProfile(request.fullName().strip(), PhoneNumbers.normalize(request.phone()));
        return toResponse(user);
    }

    private static ProfileResponse toResponse(AppUser user) {
        return new ProfileResponse(user.getEmail(), user.getFullName(), user.getPhone());
    }
}
