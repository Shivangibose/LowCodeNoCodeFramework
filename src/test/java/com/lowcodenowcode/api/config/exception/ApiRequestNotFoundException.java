package com.lowcodenowcode.api.config.exception;

public class ApiRequestNotFoundException extends ApiConfigException {
    public ApiRequestNotFoundException(String requestKey) {
        super("No API request config found for key: " + requestKey);
    }
}
