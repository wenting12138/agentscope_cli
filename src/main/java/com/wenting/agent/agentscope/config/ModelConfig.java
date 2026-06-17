package com.wenting.agent.agentscope.config;

public record ModelConfig(
        ModelProviderType type,
        String name,
        String url,
        String apiKey
) {

    public ModelConfig {
        type = type == null ? ModelProviderType.OLLAMA : type;
    }
}
