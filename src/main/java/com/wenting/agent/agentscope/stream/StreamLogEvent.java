package com.wenting.agent.agentscope.stream;

public record StreamLogEvent(
        String category,
        String phase,
        String message
) {
}
