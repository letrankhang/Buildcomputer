package com.buildpc.identity.service;

import java.time.Clock;
import java.util.List;

import com.buildpc.identity.dto.AddressRequest;
import com.buildpc.identity.dto.AddressResponse;
import com.buildpc.identity.entity.UserAddress;
import com.buildpc.identity.repository.AppUserRepository;
import com.buildpc.identity.repository.UserAddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Why: every change locks the user first, so parallel requests keep one default address and respect the limit.
@Service
@RequiredArgsConstructor
public class AddressService {

    private static final int LIMIT = 20;

    private final AppUserRepository users;
    private final UserAddressRepository addresses;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<AddressResponse> list(long userId) {
        return addresses.findByUserIdOrderByDefaultAddressDescIdDesc(userId).stream()
                .map(AddressService::toResponse)
                .toList();
    }

    @Transactional
    public AddressResponse add(long userId, AddressRequest request) {
        users.lockById(userId).orElseThrow(AccountNotFoundException::new);
        var count = addresses.countByUserId(userId);
        if (count >= LIMIT) {
            throw new TooManyAddressesException(LIMIT);
        }
        var address = new UserAddress(userId, clock.instant());
        apply(request, address, count == 0);
        return toResponse(addresses.save(address));
    }

    @Transactional
    public AddressResponse update(long userId, long addressId, AddressRequest request) {
        users.lockById(userId);
        var address = addresses.findByIdAndUserId(addressId, userId).orElseThrow(AddressNotFoundException::new);
        apply(request, address, false);
        return toResponse(address);
    }

    @Transactional
    public void delete(long userId, long addressId) {
        users.lockById(userId);
        var address = addresses.findByIdAndUserId(addressId, userId).orElseThrow(AddressNotFoundException::new);
        addresses.delete(address);
        // Why: Hibernate would otherwise update before it deletes, and two rows would be the default.
        addresses.flush();
        if (address.isDefaultAddress()) {
            addresses.findFirstByUserIdOrderByIdDesc(userId).ifPresent(UserAddress::makeDefault);
        }
    }

    private void apply(AddressRequest request, UserAddress address, boolean first) {
        if ((request.makeDefault() || first) && !address.isDefaultAddress()) {
            addresses.clearDefault(address.getUserId());
            address.makeDefault();
        }
        address.change(request.recipient().strip(), PhoneNumbers.normalize(request.phone()), request.province(),
                request.ward().strip(), request.street().strip());
    }

    private static AddressResponse toResponse(UserAddress address) {
        return new AddressResponse(address.getId(), address.getRecipient(), address.getPhone(),
                address.getProvince(), address.getWard(), address.getStreet(), address.isDefaultAddress());
    }
}
