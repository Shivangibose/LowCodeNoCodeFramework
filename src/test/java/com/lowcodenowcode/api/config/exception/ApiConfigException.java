package com.lowcodenowcode.api.config.exception;

public class ApiConfigException extends RuntimeException {
    public ApiConfigException(String message) {
        super(message);
    }

    public ApiConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
