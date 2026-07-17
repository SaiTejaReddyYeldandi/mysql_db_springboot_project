package com.saiteja.operations.server;

public enum ServerLifecycleStatus {
    PROVISIONING("provisioning"),
    ONLINE("online"),
    MAINTENANCE("maintenance"),
    OFFLINE("offline"),
    RETIRED("retired");

    private final String databaseValue;

    ServerLifecycleStatus(String databaseValue) {
        this.databaseValue = databaseValue;
    }

    public String databaseValue() {
        return databaseValue;
    }

    public static ServerLifecycleStatus fromDatabaseValue(String value) {
        for (var status : values()) {
            if (status.databaseValue.equals(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown server lifecycle status: " + value);
    }
}
