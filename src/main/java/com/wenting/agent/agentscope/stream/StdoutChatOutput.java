package com.wenting.agent.agentscope.stream;

public final class StdoutChatOutput implements ChatOutput {

    @Override
    public void println(String text) {
        System.out.println(text == null ? "" : text);
    }
}
