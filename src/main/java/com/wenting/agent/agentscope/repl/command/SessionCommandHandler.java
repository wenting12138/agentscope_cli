package com.wenting.agent.agentscope.repl.command;

import com.wenting.agent.agentscope.repl.ReplContext;
import com.wenting.agent.agentscope.stream.TerminalOutput;

public final class SessionCommandHandler implements ReplCommandHandler {

    private static final String COMMAND = "/session";

    @Override
    public boolean matches(String input) {
        return COMMAND.equalsIgnoreCase(input) || input.regionMatches(true, 0, COMMAND + " ", 0, COMMAND.length() + 1);
    }

    @Override
    public void handle(String input, ReplContext context) {
        if (COMMAND.equalsIgnoreCase(input)) {
            TerminalOutput.println("Current sessionId=" + context.sessionContext().displaySessionId());
            return;
        }

        String sessionId = input.substring(COMMAND.length()).trim();
        if (sessionId.isEmpty()) {
            TerminalOutput.println("Usage: /session <id>");
            return;
        }

        context.sessionContext().useSession(sessionId);
        TerminalOutput.println("Switched session. sessionId=" + context.sessionContext().sessionId());
    }
}
