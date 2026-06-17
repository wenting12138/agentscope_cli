package com.wenting.agent.agentscope.repl.command;

import com.wenting.agent.agentscope.repl.ConversationClipboard;
import com.wenting.agent.agentscope.repl.ReplContext;
import com.wenting.agent.agentscope.stream.TerminalOutput;

public final class CopyCommandHandler implements ReplCommandHandler {

    @Override
    public boolean matches(String input) {
        return "/copy".equalsIgnoreCase(input);
    }

    @Override
    public void handle(String input, ReplContext context) {
        boolean copied = ConversationClipboard.copyTranscript(context.sessionContext().messages());
        if (copied) {
            TerminalOutput.println("Copied current conversation to clipboard.");
        } else {
            TerminalOutput.println("[error] Clipboard is unavailable in this terminal session.");
        }
    }
}
