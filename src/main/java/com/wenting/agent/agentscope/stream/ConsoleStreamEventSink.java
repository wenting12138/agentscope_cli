package com.wenting.agent.agentscope.stream;

public final class ConsoleStreamEventSink implements StreamEventSink {

    private final StringBuilder inlineBuffer = new StringBuilder();

    @Override
    public void emit(StreamLogEvent event) {
        TerminalOutput.println(format(event));
    }

    @Override
    public void startBlock(String category, String header) {
        inlineBuffer.setLength(0);
        inlineBuffer.append("[").append(category).append("] ");
        if (header != null && !header.isBlank()) {
            inlineBuffer.append(header);
        }
    }

    @Override
    public void appendInline(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        inlineBuffer.append(text);
    }

    @Override
    public void finishInlineBlock() {
        if (inlineBuffer.length() == 0) {
            return;
        }
        TerminalOutput.println(inlineBuffer.toString());
        inlineBuffer.setLength(0);
    }

    @Override
    public void endBlock(StreamLogEvent event) {
        inlineBuffer.setLength(0);
        emit(event);
    }

    private String format(StreamLogEvent event) {
        if (event.message() == null || event.message().isBlank()) {
            return "[" + event.category() + ":" + event.phase() + "]";
        }
        return "[" + event.category() + ":" + event.phase() + "] " + event.message();
    }
}
