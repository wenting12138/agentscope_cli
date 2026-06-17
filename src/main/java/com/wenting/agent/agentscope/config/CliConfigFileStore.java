package com.wenting.agent.agentscope.config;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CliConfigFileStore {

    private static final String DEFAULT_CONFIG_JSON = """
{
  "model": {
    "type": "ollama",
    "name": "qwen2.5:14b-8k",
    "url": "http://127.0.0.1:11434",
    "apiKey": ""
  }
}
""";

    private CliConfigFileStore() {
    }

    public static CliConfigFile load(Path configPath) {
        ensureExists(configPath);
        try {
            String json = Files.readString(configPath);
            JSONObject root = JSON.parseObject(json);
            JSONObject modelObject = root == null ? null : root.getJSONObject("model");
            ModelConfig model = modelObject == null
                    ? defaultModelConfig()
                    : new ModelConfig(
                    ModelProviderType.parse(modelObject.getString("type")),
                    blankToDefault(modelObject.getString("name"), defaultModelConfig().name()),
                    blankToDefault(modelObject.getString("url"), defaultModelConfig().url()),
                    blankToEmpty(modelObject.getString("apiKey"))
            );
            return new CliConfigFile(model);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read config file: " + configPath, ex);
        }
    }

    private static void ensureExists(Path configPath) {
        try {
            if (Files.exists(configPath)) {
                return;
            }
            Path parent = configPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(configPath, DEFAULT_CONFIG_JSON);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to initialize config file: " + configPath, ex);
        }
    }

    private static ModelConfig defaultModelConfig() {
        return new ModelConfig(
                ModelProviderType.OLLAMA,
                "qwen2.5:14b-8k",
                "http://127.0.0.1:11434",
                ""
        );
    }

    private static String blankToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String blankToEmpty(String value) {
        return value == null ? "" : value;
    }
}
