package com.saiteja.operations.common.error;

public class StaleResourceException extends RuntimeException {

    public StaleResourceException(String message) {
        super(message);
    }
}
