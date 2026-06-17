package com.wenting.agent.agentscope.repl.command;

import com.wenting.agent.agentscope.repl.ReplContext;
import com.wenting.agent.agentscope.stream.TerminalOutput;

public final class NewSessionCommandHandler implements ReplCommandHandler {

    @Override
    public boolean matches(String input) {
        return "/new".equalsIgnoreCase(input);
    }

    @Override
    public void handle(String input, ReplContext context) {
        context.sessionContext().resetSession();
        TerminalOutput.println("Started a new conversation. sessionId=" + context.sessionContext().sessionId());
    }
}
