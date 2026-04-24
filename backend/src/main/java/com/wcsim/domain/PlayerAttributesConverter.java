package com.wcsim.domain;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Map;

@Converter(autoApply = false)
public class PlayerAttributesConverter implements AttributeConverter<Map<String, Integer>, String> {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<Map<String, Integer>> TYPE = new TypeReference<>() {};

    @Override
    public String convertToDatabaseColumn(Map<String, Integer> attributes) {
        if (attributes == null) {
            return "{}";
        }
        try {
            return MAPPER.writeValueAsString(attributes);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize player attributes", e);
        }
    }

    @Override
    public Map<String, Integer> convertToEntityAttribute(String dbValue) {
        if (dbValue == null || dbValue.isBlank()) {
            return Map.of();
        }
        try {
            return MAPPER.readValue(dbValue, TYPE);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to deserialize player attributes: " + dbValue, e);
        }
    }
}
