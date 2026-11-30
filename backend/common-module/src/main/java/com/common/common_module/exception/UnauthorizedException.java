package com.common.common_module.exception;

public class UnauthorizedException extends BusinessException {
    public UnauthorizedException(String message) {
        super("UNAUTHORIZED", message, 401);
    }

    public UnauthorizedException(String code, String message) {
        super(code, message, 401);
    }
}
