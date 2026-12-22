package com.buildpc.payment.client;

public record GatewayResult(String transactionId, long reference, long amount, boolean paid) {
}
