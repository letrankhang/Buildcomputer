package com.buildpc.invoice.client;

public class InvoiceRejectedException extends RuntimeException {

    public InvoiceRejectedException(String reasonForStaff) {
        super(reasonForStaff);
    }
}
