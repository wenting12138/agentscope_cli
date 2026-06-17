package com.wenting.agent.agentscope.repl;

import com.wenting.agent.agentscope.stream.ChatOutput;
import org.jline.reader.LineReader;

public final class JLineChatOutput implements ChatOutput {

    private final LineReader lineReader;

    public JLineChatOutput(LineReader lineReader) {
        this.lineReader = lineReader;
    }

    @Override
    public void println(String text) {
        lineReader.printAbove(text == null ? "" : text);
    }
}
