package com.wenting.agent.agentscope.context;

public final class CliStreamContext {

    private boolean verboseStream;

    public CliStreamContext(boolean verboseStream) {
        this.verboseStream = verboseStream;
    }

    public boolean verboseStream() {
        return verboseStream;
    }

    public void setVerboseStream(boolean verboseStream) {
        this.verboseStream = verboseStream;
    }
}
