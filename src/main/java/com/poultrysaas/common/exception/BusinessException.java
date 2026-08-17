package com.poultrysaas.common.exception;

import org.springframework.http.HttpStatus;

public class BusinessException extends ApiException {

    public BusinessException(String message) {
        this("BUSINESS_ERROR", message);
    }

    public BusinessException(String code, String message) {
        super(HttpStatus.BAD_REQUEST, code, message);
    }

    protected BusinessException(HttpStatus status, String code, String message) {
        super(status, code, message);
    }
}
