package com.wcsim.seeder.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.wcsim.seeder.model.TeamSpec;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public final class TeamsConfig {

    private static final ObjectMapper YAML = new ObjectMapper(new YAMLFactory());

    private TeamsConfig() {}

    public static List<TeamSpec> loadDefault() {
        return loadFromClasspath("teams.yaml");
    }

    public static List<TeamSpec> loadFromClasspath(String resource) {
        try (InputStream in = TeamsConfig.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Classpath resource not found: " + resource);
            }
            return YAML.readValue(in, new TypeReference<List<TeamSpec>>() {});
        } catch (IOException e) {
            throw new IllegalStateException("Failed to parse " + resource, e);
        }
    }
}
