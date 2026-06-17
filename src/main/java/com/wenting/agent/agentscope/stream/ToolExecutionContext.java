package com.wenting.agent.agentscope.stream;

import java.util.LinkedHashSet;
import java.util.Set;

public final class ToolExecutionContext {

    private final StringBuilder lastVerboseBlock = new StringBuilder();
    private final Set<String> toolCallNames = new LinkedHashSet<>();
    private String activeVerboseLabel;

    public StringBuilder lastVerboseBlock() {
        return lastVerboseBlock;
    }

    public String activeVerboseLabel() {
        return activeVerboseLabel;
    }

    public void setActiveVerboseLabel(String activeVerboseLabel) {
        this.activeVerboseLabel = activeVerboseLabel;
    }

    public void recordToolCall(String toolName) {
        if (toolName == null || toolName.isBlank()) {
            return;
        }
        toolCallNames.add(toolName);
    }

    public Set<String> toolCallNames() {
        return Set.copyOf(toolCallNames);
    }

    public void reset() {
        lastVerboseBlock.setLength(0);
        activeVerboseLabel = null;
    }
}
