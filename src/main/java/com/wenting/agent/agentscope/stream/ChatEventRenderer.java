package com.wenting.agent.agentscope.stream;

import io.agentscope.core.event.AgentEndEvent;
import io.agentscope.core.event.AgentEvent;
import io.agentscope.core.event.AgentStartEvent;
import io.agentscope.core.event.ExceedMaxItersEvent;
import io.agentscope.core.event.ModelCallEndEvent;
import io.agentscope.core.event.RequestStopEvent;
import io.agentscope.core.event.TextBlockDeltaEvent;
import io.agentscope.core.message.GenerateReason;

public final class ChatEventRenderer {

    private final boolean verboseStream;
    private final ChatMessageRenderer messageRenderer;
    private final ToolEventRenderer toolEventRenderer = new ToolEventRenderer();
    private final StreamSummaryContext summaryContext;
    private int agentDepth;

    public ChatEventRenderer(
            boolean verboseStream,
            ChatMessageRenderer messageRenderer,
            StreamSummaryContext summaryContext
    ) {
        this.verboseStream = verboseStream;
        this.messageRenderer = messageRenderer;
        this.summaryContext = summaryContext;
    }

    public boolean render(AgentEvent event) {
        if (event == null) {
            return false;
        }

        if (event instanceof AgentStartEvent) {
            agentDepth++;
            return false;
        }

        if (event instanceof AgentEndEvent) {
            agentDepth = Math.max(0, agentDepth - 1);
            if (agentDepth == 0) {
                TerminalOutput.printSeparator();
            }
            return agentDepth == 0;
        }

        if (agentDepth > 1) {
            return false;
        }

        if (event instanceof TextBlockDeltaEvent textEvent) {
            messageRenderer.appendAssistantDelta(textEvent.getDelta());
            return false;
        }

        if (event instanceof ModelCallEndEvent modelCallEndEvent) {
            summaryContext.setLastUsage(modelCallEndEvent.getUsage());
            return false;
        }

        if (event instanceof RequestStopEvent requestStopEvent) {
            summaryContext.setLastReason(requestStopEvent.getGenerateReason());
            return false;
        }

        if (event instanceof ExceedMaxItersEvent) {
            summaryContext.setLastReason(GenerateReason.MAX_ITERATIONS);
            return false;
        }

        if (!verboseStream) {
            return false;
        }

        return toolEventRenderer.render(event);
    }
}
