package com.futuretech.shared.infrastructure.persistence;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.UUID;

@Converter(autoApply = true)
public class LenientUuidConverter implements AttributeConverter<UUID, String> {

    @Override
    public String convertToDatabaseColumn(UUID uuid) {
        if (uuid == null) return null;
        return uuid.toString();
    }

    @Override
    public UUID convertToEntityAttribute(String dbData) {
        if (dbData == null) return null;
        if (dbData.indexOf('-') == -1 && dbData.length() == 32) {
            return UUID.fromString(
                dbData.substring(0, 8) + '-' +
                dbData.substring(8, 12) + '-' +
                dbData.substring(12, 16) + '-' +
                dbData.substring(16, 20) + '-' +
                dbData.substring(20)
            );
        }
        return UUID.fromString(dbData);
    }
}
