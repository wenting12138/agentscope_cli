package com.wenting.agent.agentscope.agent;

import com.wenting.agent.agentscope.config.ModelConfig;
import com.wenting.agent.agentscope.config.ModelProviderType;
import com.wenting.agent.agentscope.context.CliConfigurationContext;
import io.agentscope.core.model.AnthropicChatModel;
import io.agentscope.core.model.GenerateOptions;
import io.agentscope.core.model.Model;
import io.agentscope.core.model.OllamaChatModel;
import io.agentscope.core.model.OpenAIChatModel;

public final class ModelFactory {

    private ModelFactory() {
    }

    public static Model build(CliConfigurationContext configurationContext) {
        ModelConfig model = configurationContext.model();
        GenerateOptions generateOptions = GenerateOptions.builder()
                .modelName(model.name())
                .build();

        return new SafeModel(createModel(model), generateOptions);
    }

    private static Model createModel(ModelConfig model) {
        return switch (model.type()) {
            case OLLAMA -> OllamaChatModel.builder()
                    .baseUrl(model.url())
                    .modelName(model.name())
                    .build();
            case OPENAI -> {
                OpenAIChatModel.Builder builder = OpenAIChatModel.builder()
                        .baseUrl(model.url())
                        .modelName(model.name());
                if (hasText(model.apiKey())) {
                    builder.apiKey(model.apiKey());
                }
                yield builder.build();
            }
            case ANTHROPIC -> {
                AnthropicChatModel.Builder builder = AnthropicChatModel.builder()
                        .baseUrl(model.url())
                        .modelName(model.name());
                if (hasText(model.apiKey())) {
                    builder.apiKey(model.apiKey());
                }
                yield builder.build();
            }
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
