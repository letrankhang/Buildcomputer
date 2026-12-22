package com.buildpc.cart.service;

public record CartOwner(Long userId, String guestKey) {

    @Override
    public String toString() {
        return "CartOwner[userId=" + userId + "]";
    }
}
