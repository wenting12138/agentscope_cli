package com.wenting.agent.agentscope.cli;

import java.nio.file.Path;

public record CliOptions(
        boolean showHelp,
        boolean planMode,
        boolean allowShellInPlanMode,
        boolean customSystemPrompt,
        UiMode uiMode,
        String modelType,
        String modelName,
        String modelUrl,
        String modelApiKey,
        String message,
        String userId,
        String sessionId,
        Path configFile,
        Path sysWorkspace,
        Path userWorkspace,
        String skillsDir,
        String agentName,
        String systemPrompt,
        String planDirectory,
        int compactionTrigger,
        int compactionKeep,
        boolean verboseStream
) {

    public boolean hasMessage() {
        return message != null && !message.isBlank();
    }
}
