package com.wenting.agent.agentscope.repl.command;

import com.wenting.agent.agentscope.repl.ReplContext;
import com.wenting.agent.agentscope.stream.TerminalOutput;

public final class VerboseCommandHandler implements ReplCommandHandler {

    private static final String COMMAND = "/verbose";

    @Override
    public boolean matches(String input) {
        return COMMAND.equalsIgnoreCase(input) || input.regionMatches(true, 0, COMMAND + " ", 0, COMMAND.length() + 1);
    }

    @Override
    public void handle(String input, ReplContext context) {
        if (COMMAND.equalsIgnoreCase(input)) {
            printStatus(context);
            return;
        }

        String mode = input.substring(COMMAND.length()).trim().toLowerCase();
        if (!"on".equals(mode) && !"off".equals(mode)) {
            TerminalOutput.println("Usage: /verbose <on|off>");
            return;
        }

        context.setVerboseStream("on".equals(mode));
        printStatus(context);
    }

    private void printStatus(ReplContext context) {
        TerminalOutput.println("verbose-stream=" + (context.verboseStream() ? "on" : "off"));
    }
}
