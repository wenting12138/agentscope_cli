package com.wenting.agent.agentscope.stream;

public interface ChatOutput {

    void println(String text);

    default boolean supportsAnsi() {
        return true;
    }
}
