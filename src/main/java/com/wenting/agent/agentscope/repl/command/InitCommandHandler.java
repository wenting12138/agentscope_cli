package com.wenting.agent.agentscope.repl.command;

import com.wenting.agent.agentscope.ChatStreamer;
import com.wenting.agent.agentscope.context.CliChatMessage;
import com.wenting.agent.agentscope.prompt.InitCommandPrompt;
import com.wenting.agent.agentscope.repl.ReplContext;

public final class InitCommandHandler implements ReplCommandHandler {

    public static final String COMMAND = "/init";

    @Override
    public boolean matches(String input) {
        return COMMAND.equalsIgnoreCase(input);
    }

    @Override
    public void handle(String input, ReplContext context) {
        context.sessionContext().appendMessage(
                new CliChatMessage(CliChatMessage.MessageKind.USER, COMMAND)
        );
        ChatStreamer.streamAnswer(
                context.agent(),
                context.runtimeContext().replTurn(InitCommandPrompt.PROMPT)
        );
    }
}
