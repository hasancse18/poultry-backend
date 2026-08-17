package com.poultrysaas.common.exception;

public class TenantAccessDeniedException extends ForbiddenException {

    public TenantAccessDeniedException() {
        this("You do not have access to this organization's data");
    }

    public TenantAccessDeniedException(String message) {
        super(message);
    }
}
