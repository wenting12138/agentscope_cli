package com.wenting.agent.agentscope.context;

import java.util.ArrayList;
import java.util.List;

public record CliSessionSnapshot(String currentSessionId, List<String> sessionIds) {

    public CliSessionSnapshot {
        sessionIds = List.copyOf(sessionIds);
    }

    public static CliSessionSnapshot withSingleSession(String sessionId) {
        return new CliSessionSnapshot(sessionId, new ArrayList<>(List.of(sessionId)));
    }

    public static CliSessionSnapshot empty() {
        return new CliSessionSnapshot(null, List.of());
    }
}
