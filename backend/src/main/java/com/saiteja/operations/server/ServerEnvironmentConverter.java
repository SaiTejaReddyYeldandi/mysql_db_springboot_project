package com.saiteja.operations.server;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class ServerEnvironmentConverter implements AttributeConverter<ServerEnvironment, String> {

    @Override
    public String convertToDatabaseColumn(ServerEnvironment attribute) {
        return attribute == null ? null : attribute.databaseValue();
    }

    @Override
    public ServerEnvironment convertToEntityAttribute(String databaseValue) {
        return databaseValue == null ? null : ServerEnvironment.fromDatabaseValue(databaseValue);
    }
}
