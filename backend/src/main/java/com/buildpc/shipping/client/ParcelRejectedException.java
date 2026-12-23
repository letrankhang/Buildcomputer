package com.buildpc.shipping.client;

public class ParcelRejectedException extends RuntimeException {

    public ParcelRejectedException(String message) {
        super(message);
    }
}
