package com.saiteja.operations.server;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class ServerLifecycleStatusConverter
        implements AttributeConverter<ServerLifecycleStatus, String> {

    @Override
    public String convertToDatabaseColumn(ServerLifecycleStatus attribute) {
        return attribute == null ? null : attribute.databaseValue();
    }

    @Override
    public ServerLifecycleStatus convertToEntityAttribute(String databaseValue) {
        return databaseValue == null ? null : ServerLifecycleStatus.fromDatabaseValue(databaseValue);
    }
}
