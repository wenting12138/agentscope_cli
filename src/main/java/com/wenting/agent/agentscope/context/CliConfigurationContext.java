package com.wenting.agent.agentscope.context;

import com.wenting.agent.agentscope.config.ModelConfig;

import java.nio.file.Path;

public record CliConfigurationContext(
        boolean showHelp,
        boolean planMode,
        boolean allowShellInPlanMode,
        boolean customSystemPrompt,
        ModelConfig model,
        String message,
        String userId,
        Path configFile,
        Path sysWorkspace,
        Path userWorkspace,
        String skillsDir,
        String agentName,
        String systemPrompt,
        String planDirectory,
        int compactionTrigger,
        int compactionKeep
) {

    public boolean hasMessage() {
        return message != null && !message.isBlank();
    }

    public String modelId() {
        return model.name();
    }

    public String baseUrl() {
        return model.url();
    }
}
