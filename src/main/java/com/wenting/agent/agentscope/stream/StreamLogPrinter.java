package com.wenting.agent.agentscope.stream;

public final class StreamLogPrinter {

    private final StreamEventSink sink;

    public StreamLogPrinter() {
        this(new ConsoleStreamEventSink());
    }

    public StreamLogPrinter(StreamEventSink sink) {
        this.sink = sink;
    }

    public void print(StreamLogEvent event, boolean enabled) {
        if (!enabled || event == null) {
            return;
        }
        sink.emit(event);
    }

    public void startBlock(String category, String header) {
        sink.startBlock(category, header);
    }

    public void appendInline(String text) {
        sink.appendInline(text);
    }

    public void finishInlineBlock() {
        sink.finishInlineBlock();
    }

    public void endBlock(String category, String suffix) {
        if (suffix == null || suffix.isBlank()) {
            sink.endBlock(new StreamLogEvent(category, "done", null));
            return;
        }
        sink.endBlock(new StreamLogEvent(category, "done", suffix));
    }
}
