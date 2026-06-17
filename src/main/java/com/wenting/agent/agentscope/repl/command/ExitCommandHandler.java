package com.wenting.agent.agentscope.repl.command;

import com.wenting.agent.agentscope.repl.ReplContext;

public final class ExitCommandHandler implements ReplCommandHandler {

    @Override
    public boolean matches(String input) {
        return "/exit".equalsIgnoreCase(input) || "/quit".equalsIgnoreCase(input);
    }

    @Override
    public void handle(String input, ReplContext context) {
        context.requestExit();
    }
}
