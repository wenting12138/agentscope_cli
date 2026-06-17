package com.wenting.agent.agentscope.stream;

import io.agentscope.core.message.GenerateReason;
import io.agentscope.core.model.ChatUsage;

public final class StreamSummaryContext {

    private ChatUsage lastUsage;
    private GenerateReason lastReason;
    private boolean finished;

    public ChatUsage lastUsage() {
        return lastUsage;
    }

    public void setLastUsage(ChatUsage lastUsage) {
        this.lastUsage = lastUsage;
    }

    public GenerateReason lastReason() {
        return lastReason;
    }

    public void setLastReason(GenerateReason lastReason) {
        this.lastReason = lastReason;
    }

    public boolean finished() {
        return finished;
    }

    public void markFinished() {
        this.finished = true;
    }
}
