package com.wenting.agent.agentscope.stream;

import io.agentscope.core.event.AgentEvent;

public final class StreamPrinter {

    private final boolean verboseStream;
    private final ChatMessageRenderer messageRenderer = new ChatMessageRenderer();
    private final StreamSummaryContext summaryContext = new StreamSummaryContext();
    private final ChatEventRenderer eventRenderer;

    public StreamPrinter(boolean verboseStream) {
        this.verboseStream = verboseStream;
        this.eventRenderer = new ChatEventRenderer(verboseStream, messageRenderer, summaryContext);
    }

    public void accept(AgentEvent event) {
        if (eventRenderer.render(event)) {
            finish();
        }
    }

    public void finish() {
        if (summaryContext.finished()) {
            return;
        }
        messageRenderer.finishAssistant();
        if (verboseStream) {
            messageRenderer.printDone(summaryContext);
        }
        summaryContext.markFinished();
    }
}
