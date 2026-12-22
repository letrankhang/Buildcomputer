package com.buildpc.identity.service;

import java.time.Clock;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.common.outbox.OutboxService;
import com.buildpc.common.security.Actor;
import com.buildpc.common.web.PageResponse;
import com.buildpc.identity.dto.AccessOptions;
import com.buildpc.identity.dto.AccountResponse;
import com.buildpc.identity.dto.AccountSummary;
import com.buildpc.identity.dto.CreateStaffRequest;
import com.buildpc.identity.dto.ExtraPermissionsRequest;
import com.buildpc.identity.dto.UpdateAccountRequest;
import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.entity.Permission;
import com.buildpc.identity.entity.Role;
import com.buildpc.identity.repository.AppUserRepository;
import com.buildpc.identity.repository.PermissionRepository;
import com.buildpc.identity.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Why: nobody can lock or demote themselves and changes run one by one, so an active Admin always remains.
@Service
@RequiredArgsConstructor
public class AccountAdminService {

    static final String MANAGE = "user:manage";

    private final AppUserRepository users;
    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final SessionService sessions;
    private final TokenVersionService tokenVersions;
    private final AuditService audit;
    private final OutboxService outbox;
    private final PasswordEncoder passwords;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<AccountSummary> search(String text, String role, Boolean locked, int page, int size) {
        var pattern = "%" + text.strip().toLowerCase(Locale.ROOT).replaceAll("([\\\\%_])", "\\\\$1") + "%";
        var found = users.search(pattern, role, locked, PageRequest.of(page, size, Sort.by("id").descending()));
        var items = found.map(user -> new AccountSummary(user.getId(), user.getEmail(), user.getFullName(),
                user.getRole().getName(), user.isLocked(), user.getCreatedAt())).getContent();
        return new PageResponse<>(items, page, size, found.getTotalElements());
    }

    @Transactional(readOnly = true)
    public AccountResponse get(long id) {
        return toResponse(users.findById(id).orElseThrow(AccountNotFoundException::new));
    }

    @Transactional(readOnly = true)
    public AccessOptions options() {
        return new AccessOptions(
                roles.findAll(Sort.by("id")).stream()
                        .map(role -> new AccessOptions.RoleOption(role.getCode(), role.getName(), role.isStaff(),
                                role.getPermissions().stream().map(Permission::getCode).sorted().toList()))
                        .toList(),
                permissions.findAll(Sort.by("code")).stream()
                        .map(item -> new AccessOptions.PermissionOption(item.getCode(), item.getName()))
                        .toList());
    }

    @Transactional
    public AccountResponse createStaff(Actor actor, CreateStaffRequest request) {
        var manager = lockManager(actor);
        var role = role(request.role());
        if (!role.isStaff()) {
            throw new InvalidRoleException();
        }
        requireMayGrant(manager, role);
        var email = AppUser.normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new EmailTakenException();
        }
        // Why: nobody knows this password; the invitation leads to the page that sets a new one.
        var user = new AppUser(email, passwords.encode(UUID.randomUUID().toString()), request.fullName().strip(),
                role, clock.instant());
        user.changeProfile(user.getFullName(), PhoneNumbers.normalize(request.phone()));
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new EmailTakenException();
        }
        audit.record(actor, "ACCOUNT_CREATED", target(user), null, AccountState.of(user));
        outbox.publish(StaffInvitation.EVENT, new StaffInvitation.Invited(user.getId()));
        return toResponse(user);
    }

    @Transactional
    public AccountResponse update(Actor actor, long id, UpdateAccountRequest request) {
        return change(actor, id, "ACCOUNT_UPDATED", (manager, user) -> {
            user.changeProfile(request.fullName().strip(), PhoneNumbers.normalize(request.phone()));
            var role = role(request.role());
            if (!role.getCode().equals(user.getRole().getCode())) {
                requireOther(manager, user);
                requireMayGrant(manager, role);
                user.changeRole(role);
            }
        });
    }

    @Transactional
    public AccountResponse setLocked(Actor actor, long id, boolean locked) {
        return change(actor, id, locked ? "ACCOUNT_LOCKED" : "ACCOUNT_UNLOCKED", (manager, user) -> {
            requireOther(manager, user);
            if (locked != user.isLocked()) {
                user.setLockedAt(locked ? clock.instant() : null);
            }
        });
    }

    @Transactional
    public AccountResponse setExtraPermissions(Actor actor, long id, ExtraPermissionsRequest request) {
        return change(actor, id, "PERMISSIONS_CHANGED", (manager, user) -> {
            requireOther(manager, user);
            var wanted = permissions.findAll().stream()
                    .filter(item -> request.permissions().contains(item.getCode()))
                    .collect(Collectors.toSet());
            if (wanted.size() != request.permissions().size() || !wanted.isEmpty() && !user.getRole().isStaff()) {
                throw new InvalidPermissionException();
            }
            var added = new HashSet<>(request.permissions());
            user.extraPermissionCodes().forEach(added::remove);
            requireHolds(manager, added);
            user.changeExtraPermissions(wanted);
        });
    }

    private AccountResponse change(Actor actor, long id, String action, BiConsumer<AppUser, AppUser> edit) {
        var manager = lockManager(actor);
        var user = users.lockById(id).orElseThrow(AccountNotFoundException::new);
        if (user.getRole().isAdmin() && !manager.getRole().isAdmin()) {
            throw new BeyondOwnRightsException();
        }
        var before = AccountState.of(user);
        edit.accept(manager, user);
        var after = AccountState.of(user);
        if (!after.equals(before)) {
            // Why: saved first, because a later write of all columns would undo the new token version.
            users.flush();
            audit.record(actor, action, target(user), before, after);
            if (after.locked()) {
                sessions.endAll(id);
            } else if (!after.sameAccess(before)) {
                tokenVersions.revokeAccessTokens(id);
            }
        }
        return toResponse(user);
    }

    // Why: another manager may have locked this one since the access token was checked.
    private AppUser lockManager(Actor actor) {
        roles.lockByCode(Role.ADMIN).orElseThrow();
        return users.findById(actor.userId())
                .filter(manager -> !manager.isLocked() && manager.permissionCodes().contains(MANAGE))
                .orElseThrow(() -> new AccessDeniedException("No longer a manager"));
    }

    private Role role(String code) {
        return roles.findAll().stream()
                .filter(role -> role.getCode().equals(code))
                .findFirst()
                .orElseThrow(InvalidRoleException::new);
    }

    private static void requireOther(AppUser manager, AppUser user) {
        if (manager.getId().equals(user.getId())) {
            throw new OwnAccountException();
        }
    }

    private static void requireMayGrant(AppUser manager, Role role) {
        if (role.isAdmin() && !manager.getRole().isAdmin()) {
            throw new BeyondOwnRightsException();
        }
        requireHolds(manager, role.getPermissions().stream().map(Permission::getCode).toList());
    }

    private static void requireHolds(AppUser manager, Collection<String> granted) {
        if (!manager.getRole().isAdmin() && !manager.permissionCodes().containsAll(granted)) {
            throw new BeyondOwnRightsException();
        }
    }

    private static AuditTarget target(AppUser user) {
        return new AuditTarget("ACCOUNT", user.getId(), user.getEmail());
    }

    private static AccountResponse toResponse(AppUser user) {
        return new AccountResponse(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
                user.getRole().getCode(), user.extraPermissionCodes(), user.isLocked(), user.getCreatedAt());
    }
}
