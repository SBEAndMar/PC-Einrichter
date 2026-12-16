package org.pceinrichter.model;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public class ConfigLoader {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static List<AppEntry> load() throws IOException {
        try (InputStream in = ConfigLoader.class.getResourceAsStream("config.json")) {
            if (in == null)
                throw new IOException("config.json not found next to ConfigLoader");
            return MAPPER.readValue(in, AppConfig.class).apps();
        }
    }
    }
