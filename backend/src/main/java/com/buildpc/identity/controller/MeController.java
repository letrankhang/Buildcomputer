package com.buildpc.identity.controller;

import java.util.List;

import com.buildpc.common.security.CurrentUserId;
import com.buildpc.identity.dto.AddressRequest;
import com.buildpc.identity.dto.AddressResponse;
import com.buildpc.identity.dto.ProfileResponse;
import com.buildpc.identity.dto.UpdateProfileRequest;
import com.buildpc.identity.service.AddressService;
import com.buildpc.identity.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class MeController {

    private final ProfileService profileService;
    private final AddressService addressService;

    @GetMapping
    public ProfileResponse profile(@CurrentUserId Long userId) {
        return profileService.get(userId);
    }

    @PatchMapping
    public ProfileResponse updateProfile(@CurrentUserId Long userId, @Valid @RequestBody UpdateProfileRequest body) {
        return profileService.update(userId, body);
    }

    @GetMapping("/addresses")
    public List<AddressResponse> addresses(@CurrentUserId Long userId) {
        return addressService.list(userId);
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse addAddress(@CurrentUserId Long userId, @Valid @RequestBody AddressRequest body) {
        return addressService.add(userId, body);
    }

    @PutMapping("/addresses/{id}")
    public AddressResponse updateAddress(@CurrentUserId Long userId, @PathVariable long id,
            @Valid @RequestBody AddressRequest body) {
        return addressService.update(userId, id, body);
    }

    @DeleteMapping("/addresses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@CurrentUserId Long userId, @PathVariable long id) {
        addressService.delete(userId, id);
    }
}
