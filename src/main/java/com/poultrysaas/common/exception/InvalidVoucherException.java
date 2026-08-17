package com.poultrysaas.common.exception;

public class InvalidVoucherException extends BusinessException {

    public InvalidVoucherException(String message) {
        super("INVALID_VOUCHER", message);
    }
}
