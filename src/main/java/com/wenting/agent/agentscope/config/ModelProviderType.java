package com.wenting.agent.agentscope.config;

public enum ModelProviderType {
    OLLAMA,
    OPENAI,
    ANTHROPIC;

    public static ModelProviderType parse(String value) {
        if (value == null || value.isBlank()) {
            return OLLAMA;
        }
        return ModelProviderType.valueOf(value.trim().toUpperCase());
    }
}
