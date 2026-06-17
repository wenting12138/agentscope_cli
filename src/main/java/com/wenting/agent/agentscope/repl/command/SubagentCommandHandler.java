package com.wenting.agent.agentscope.repl.command;

import com.wenting.agent.agentscope.agent.SubagentSupport;
import com.wenting.agent.agentscope.repl.ReplContext;
import com.wenting.agent.agentscope.stream.TerminalOutput;

public final class SubagentCommandHandler implements ReplCommandHandler {

    private static final String COMMAND = "/subagent";

    @Override
    public boolean matches(String input) {
        return COMMAND.equalsIgnoreCase(input) || input.regionMatches(true, 0, COMMAND + " ", 0, COMMAND.length() + 1);
    }

    @Override
    public void handle(String input, ReplContext context) {
        if (COMMAND.equalsIgnoreCase(input) || "list".equalsIgnoreCase(input.substring(COMMAND.length()).trim())) {
            TerminalOutput.println(SubagentSupport.listActiveSubagents(context.agent()));
            return;
        }
        TerminalOutput.println("Usage: /subagent [list]");
    }
}
