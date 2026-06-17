package com.wenting.agent.agentscope.repl;

import com.wenting.agent.agentscope.AgentScopeCli;
import com.wenting.agent.agentscope.ChatStreamer;
import com.wenting.agent.agentscope.context.CliChatMessage;
import com.wenting.agent.agentscope.context.CliRuntimeContext;
import com.wenting.agent.agentscope.repl.command.ExitCommandHandler;
import com.wenting.agent.agentscope.repl.command.ClearCommandHandler;
import com.wenting.agent.agentscope.repl.command.CopyCommandHandler;
import com.wenting.agent.agentscope.repl.command.ConfigCommandHandler;
import com.wenting.agent.agentscope.repl.command.HelpCommandHandler;
import com.wenting.agent.agentscope.repl.command.InitCommandHandler;
import com.wenting.agent.agentscope.repl.command.NewSessionCommandHandler;
import com.wenting.agent.agentscope.repl.command.ReplCommandHandler;
import com.wenting.agent.agentscope.repl.command.ResumeCommandHandler;
import com.wenting.agent.agentscope.repl.command.SessionCommandHandler;
import com.wenting.agent.agentscope.repl.command.SubagentCommandHandler;
import com.wenting.agent.agentscope.repl.command.VerboseCommandHandler;
import com.wenting.agent.agentscope.stream.TerminalOutput;
import io.agentscope.harness.agent.HarnessAgent;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

public final class ReplRunner {

    private static final String PROMPT = "agentscope> ";

    private ReplRunner() {
    }

    public static void run(HarnessAgent agent, CliRuntimeContext runtimeContext) throws IOException {
        AgentScopeCli.printBanner(runtimeContext.configurationContext(), runtimeContext.sessionContext());
        ReplContext context = new ReplContext(agent, runtimeContext);
        List<ReplCommandHandler> commandHandlers = List.of(
                new ExitCommandHandler(),
                new ClearCommandHandler(),
                new CopyCommandHandler(),
                new ConfigCommandHandler(),
                new HelpCommandHandler(),
                new InitCommandHandler(),
                new NewSessionCommandHandler(),
                new ResumeCommandHandler(),
                new SessionCommandHandler(),
                new SubagentCommandHandler(),
                new VerboseCommandHandler()
        );

        try (ChatConsole console = ChatConsole.open(PROMPT, ChatInputController.commands())) {
            TerminalOutput.bind(console.chatOutput());
            printStoredTranscript(context);
            while (!context.exitRequested()) {
                String input = console.readLine(PROMPT);
                if (input == null) {
                    System.out.println();
                    return;
                }

                String trimmed = input == null ? "" : input.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (dispatchCommand(commandHandlers, trimmed, context, runtimeContext)) {
                    continue;
                }

                ChatStreamer.streamAnswer(
                        agent,
                        runtimeContext.replTurn(trimmed)
                );
            }
            TerminalOutput.clear();
        }
    }

    private static boolean dispatchCommand(
            List<ReplCommandHandler> commandHandlers,
            String input,
            ReplContext context,
            CliRuntimeContext runtimeContext
    ) {
        for (ReplCommandHandler commandHandler : commandHandlers) {
            if (commandHandler.matches(input)) {
                String beforeSessionId = context.sessionContext().sessionId();
                ChatStreamer.printTurnStrategy(runtimeContext.slashCommandTurn(input));
                commandHandler.handle(input, context);
                if (!Objects.equals(beforeSessionId, context.sessionContext().sessionId())) {
                    printStoredTranscript(context);
                }
                return true;
            }
        }
        return false;
    }

    private static void printStoredTranscript(ReplContext context) {
        List<CliChatMessage> messages = context.sessionContext().messages();
        if (messages.isEmpty()) {
            return;
        }
        TerminalOutput.println("Restored chat history for sessionId=" + context.sessionContext().displaySessionId());
        for (CliChatMessage message : messages) {
            TerminalOutput.println(formatMessage(message));
        }
    }

    private static String formatMessage(CliChatMessage message) {
        return switch (message.kind()) {
            case USER -> "You: " + message.content();
            case TOOL -> "Tool: " + message.content();
            case ERROR -> "Error: " + message.content();
            case META -> message.content();
            case SYSTEM -> message.content();
            case ASSISTANT -> message.content();
        };
    }
}
