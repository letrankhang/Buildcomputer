package com.buildpc.audit.service;

public record AuditTarget(String type, Object id, String label) {
}
