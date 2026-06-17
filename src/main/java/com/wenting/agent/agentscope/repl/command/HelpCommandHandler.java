package com.wenting.agent.agentscope.repl.command;

import com.wenting.agent.agentscope.AgentScopeCli;
import com.wenting.agent.agentscope.repl.ReplContext;

public final class HelpCommandHandler implements ReplCommandHandler {

    @Override
    public boolean matches(String input) {
        return "/help".equalsIgnoreCase(input);
    }

    @Override
    public void handle(String input, ReplContext context) {
        AgentScopeCli.printReplHelp();
    }
}
