package com.wenting.agent.agentscope.context;

public record CliSessionSummary(
        String sessionId,
        String title,
        String updatedAt,
        String workspace
) {
}
