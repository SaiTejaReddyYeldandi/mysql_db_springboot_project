package com.saiteja.operations.server;

public enum ServerEnvironment {
    DEVELOPMENT("development"),
    TEST("test"),
    STAGING("staging"),
    PRODUCTION("production");

    private final String databaseValue;

    ServerEnvironment(String databaseValue) {
        this.databaseValue = databaseValue;
    }

    public String databaseValue() {
        return databaseValue;
    }

    public static ServerEnvironment fromDatabaseValue(String value) {
        for (var environment : values()) {
            if (environment.databaseValue.equals(value)) {
                return environment;
            }
        }
        throw new IllegalArgumentException("Unknown server environment: " + value);
    }
}
