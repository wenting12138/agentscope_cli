package com.wenting.agent.agentscope.context;

import io.agentscope.core.agent.RuntimeContext;

public record CliTurnContext(
        CliSessionContext sessionContext,
        CliStreamContext streamContext,
        RequestContext requestContext
) {

    public RuntimeContext runtimeContext() {
        return sessionContext.runtimeContext();
    }

    public String agentInput() {
        return requestContext.agentInput();
    }

    public boolean verboseStream() {
        return streamContext.verboseStream();
    }

    public RequestContext requestContext() {
        return requestContext;
    }
}
