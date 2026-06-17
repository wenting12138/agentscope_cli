package com.wenting.agent.agentscope.repl;

import com.wenting.agent.agentscope.context.CliRuntimeContext;
import com.wenting.agent.agentscope.context.CliSessionContext;
import io.agentscope.harness.agent.HarnessAgent;

public final class ReplContext {

    private final HarnessAgent agent;
    private final CliRuntimeContext runtimeContext;
    private boolean exitRequested;

    public ReplContext(HarnessAgent agent, CliRuntimeContext runtimeContext) {
        this.agent = agent;
        this.runtimeContext = runtimeContext;
    }

    public HarnessAgent agent() {
        return agent;
    }

    public CliRuntimeContext runtimeContext() {
        return runtimeContext;
    }

    public CliSessionContext sessionContext() {
        return runtimeContext.sessionContext();
    }

    public boolean verboseStream() {
        return runtimeContext.streamContext().verboseStream();
    }

    public void setVerboseStream(boolean verboseStream) {
        runtimeContext.streamContext().setVerboseStream(verboseStream);
    }

    public boolean exitRequested() {
        return exitRequested;
    }

    public void requestExit() {
        this.exitRequested = true;
    }
}
