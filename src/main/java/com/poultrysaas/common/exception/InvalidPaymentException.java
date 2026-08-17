package com.poultrysaas.common.exception;

public class InvalidPaymentException extends BusinessException {

    public InvalidPaymentException(String message) {
        super("INVALID_PAYMENT", message);
    }
}
