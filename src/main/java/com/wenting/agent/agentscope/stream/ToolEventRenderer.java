package com.wenting.agent.agentscope.stream;

import io.agentscope.core.event.AgentEvent;
import io.agentscope.core.event.ToolCallDeltaEvent;
import io.agentscope.core.event.ToolCallEndEvent;
import io.agentscope.core.event.ToolCallStartEvent;
import io.agentscope.core.event.ToolResultEndEvent;
import io.agentscope.core.event.ToolResultStartEvent;
import io.agentscope.core.event.ToolResultTextDeltaEvent;

public final class ToolEventRenderer {

    private final VerboseEventPrinter verboseEventPrinter = new VerboseEventPrinter();
    private final ToolExecutionContext toolExecutionContext = new ToolExecutionContext();

    public boolean render(AgentEvent event) {
        if (event instanceof ToolCallStartEvent toolCallStartEvent) {
            toolExecutionContext.recordToolCall(toolCallStartEvent.getToolCallName());
            verboseEventPrinter.startBlock(toolExecutionContext, "tool", toolCallStartEvent.getToolCallName());
            return true;
        }
        if (event instanceof ToolCallDeltaEvent toolCallDeltaEvent) {
            verboseEventPrinter.appendDelta(toolExecutionContext, "tool", toolCallDeltaEvent.getDelta());
            return true;
        }
        if (event instanceof ToolCallEndEvent) {
            verboseEventPrinter.endBlock(toolExecutionContext, "tool");
            return true;
        }
        if (event instanceof ToolResultStartEvent || event instanceof ToolResultTextDeltaEvent) {
            return true;
        }
        if (event instanceof ToolResultEndEvent toolResultEndEvent) {
            if (!"SUCCESS".equals(String.valueOf(toolResultEndEvent.getState()))) {
                verboseEventPrinter.printFailure("tool-result", "state=" + toolResultEndEvent.getState());
            }
            TerminalOutput.printSeparator();
            return true;
        }
        return false;
    }
}
