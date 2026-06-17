package com.wenting.agent.agentscope.stream;

public final class ChatMessageRenderer {

    private final AssistantTextPrinter assistantTextPrinter = new AssistantTextPrinter();

    public void appendAssistantDelta(String delta) {
        assistantTextPrinter.printDelta(delta);
    }

    public void finishAssistant() {
        assistantTextPrinter.finish();
    }

    public void printDone(StreamSummaryContext summaryContext) {
        TerminalOutput.println(doneLine(summaryContext));
    }

    private String doneLine(StreamSummaryContext summaryContext) {
        if (summaryContext.lastReason() != null) {
            StringBuilder line = new StringBuilder("[done]");
            line.append(" reason=").append(summaryContext.lastReason().name());
            return line.toString();
        }
        if (summaryContext.lastUsage() != null) {
            StringBuilder line = new StringBuilder("[done]");
            line.append(" tokens=").append(summaryContext.lastUsage().getTotalTokens());
            line.append(" in=").append(summaryContext.lastUsage().getInputTokens());
            line.append(" out=").append(summaryContext.lastUsage().getOutputTokens());
            line.append(" time=").append(String.format("%.2fs", summaryContext.lastUsage().getTime()));
            return line.toString();
        }
        return "";
    }
}
