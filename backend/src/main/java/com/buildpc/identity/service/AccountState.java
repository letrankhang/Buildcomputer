package com.buildpc.identity.service;

import java.util.List;

import com.buildpc.identity.entity.AppUser;

record AccountState(String fullName, String phone, String role, List<String> extraPermissions, boolean locked) {

    static AccountState of(AppUser user) {
        return new AccountState(user.getFullName(), user.getPhone(), user.getRole().getCode(),
                user.extraPermissionCodes(), user.isLocked());
    }

    boolean sameAccess(AccountState other) {
        return role.equals(other.role) && extraPermissions.equals(other.extraPermissions) && locked == other.locked;
    }
}
