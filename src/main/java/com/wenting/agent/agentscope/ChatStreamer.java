package com.wenting.agent.agentscope;

import com.wenting.agent.agentscope.context.CliTurnContext;
import com.wenting.agent.agentscope.stream.StreamPrinter;
import io.agentscope.core.message.UserMessage;
import io.agentscope.harness.agent.HarnessAgent;

public final class ChatStreamer {

    private ChatStreamer() {
    }

    public static void streamAnswer(HarnessAgent agent, CliTurnContext turnContext) {
        streamOnce(
                agent,
                turnContext,
                turnContext.agentInput()
        );
    }

    public static void printTurnStrategy(CliTurnContext turnContext) {
    }

    private static void streamOnce(
            HarnessAgent agent,
            CliTurnContext turnContext,
            String input
    ) {
        StreamPrinter printer = new StreamPrinter(turnContext.verboseStream());
        agent.streamEvents(new UserMessage(input), turnContext.runtimeContext())
                .doOnNext(printer::accept)
                .blockLast();
        printer.finish();
    }
}
