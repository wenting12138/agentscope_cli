package com.wenting.agent.agentscope.stream;

public interface StreamEventSink {

    void emit(StreamLogEvent event);

    void startBlock(String category, String header);

    void appendInline(String text);

    void finishInlineBlock();

    void endBlock(StreamLogEvent event);
}
