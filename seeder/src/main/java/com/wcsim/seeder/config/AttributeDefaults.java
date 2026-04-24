package com.wcsim.seeder.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public final class AttributeDefaults {

    private static final ObjectMapper YAML = new ObjectMapper(new YAMLFactory());

    private final Map<String, Map<String, Integer>> byPosition;

    private AttributeDefaults(Map<String, Map<String, Integer>> byPosition) {
        this.byPosition = byPosition;
    }

    public Map<String, Integer> forPosition(String subPosition) {
        Map<String, Integer> map = byPosition.get(subPosition);
        if (map == null) {
            throw new IllegalArgumentException(
                    "No defaults for position '" + subPosition + "'. Add it to defaults.yaml.");
        }
        return new HashMap<>(map);
    }

    public static AttributeDefaults loadDefault() {
        return loadFromClasspath("defaults.yaml");
    }

    public static AttributeDefaults loadFromClasspath(String resource) {
        try (InputStream in = AttributeDefaults.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Classpath resource not found: " + resource);
            }
            Map<String, Map<String, Integer>> raw = YAML.readValue(in, new TypeReference<>() {});
            return new AttributeDefaults(raw);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to parse " + resource, e);
        }
    }
}
