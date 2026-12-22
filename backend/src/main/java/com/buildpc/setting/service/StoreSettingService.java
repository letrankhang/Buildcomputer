package com.buildpc.setting.service;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.common.pages.PageRefresh;
import com.buildpc.common.security.Actor;
import com.buildpc.setting.dto.BankAccount;
import com.buildpc.setting.dto.ShopInfo;
import com.buildpc.setting.dto.StoreSettings;
import com.buildpc.setting.entity.StoreSetting;
import com.buildpc.setting.repository.StoreSettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StoreSettingService {

    private final StoreSettingRepository settings;
    private final AuditService audit;
    private final PageRefresh pages;

    @Transactional(readOnly = true)
    public ShopInfo info() {
        var current = current();
        return new ShopInfo(current.getName(), current.getHotline(), current.getEmail(), current.getAddress(),
                current.getAssemblyFee());
    }

    @Transactional(readOnly = true)
    public BankAccount bank() {
        var current = current();
        return new BankAccount(current.getBankName(), current.getBankAccount(), current.getBankOwner(),
                Duration.ofHours(current.getTransferHours()));
    }

    @Transactional(readOnly = true)
    public Optional<Long> assemblyFee() {
        return Optional.ofNullable(current().getAssemblyFee());
    }

    @Transactional(readOnly = true)
    public StoreSettings get() {
        return toResponse(current());
    }

    @Transactional
    public StoreSettings save(Actor actor, StoreSettings request) {
        var filled = Stream.of(request.bankName(), request.bankAccount(), request.bankOwner())
                .filter(value -> !value.isBlank()).count();
        if (filled % 3 != 0) {
            throw new SettingException("Hãy nhập đủ ngân hàng, số tài khoản và chủ tài khoản, hoặc bỏ trống cả ba");
        }
        var current = current();
        if (!Objects.equals(request.version(), current.getVersion())) {
            throw new ObjectOptimisticLockingFailureException(StoreSetting.class, StoreSetting.ONLY);
        }
        var before = toResponse(current);
        current.setName(request.name().strip());
        current.setHotline(request.hotline().strip());
        current.setEmail(request.email().strip());
        current.setAddress(request.address().strip());
        current.setBankName(request.bankName().strip());
        current.setBankAccount(request.bankAccount().strip());
        current.setBankOwner(request.bankOwner().strip());
        current.setTransferHours(request.transferHours());
        current.setAssemblyFee(request.assemblyFee());
        settings.flush();
        var after = toResponse(current);
        audit.record(actor, "SETTINGS_CHANGED", new AuditTarget("STORE", StoreSetting.ONLY, after.name()), before,
                after);
        pages.afterCommit();
        return after;
    }

    private StoreSetting current() {
        return settings.findById(StoreSetting.ONLY).orElseThrow();
    }

    private static StoreSettings toResponse(StoreSetting current) {
        return new StoreSettings(current.getName(), current.getHotline(), current.getEmail(),
                current.getAddress(), current.getBankName(), current.getBankAccount(),
                current.getBankOwner(), current.getTransferHours(), current.getAssemblyFee(), current.getVersion());
    }
}
