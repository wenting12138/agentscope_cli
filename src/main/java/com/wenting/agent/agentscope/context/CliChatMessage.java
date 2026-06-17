package com.wenting.agent.agentscope.context;

public record CliChatMessage(
        MessageKind kind,
        String content
) {

    public CliChatMessage {
        content = content == null ? "" : content;
    }

    public enum MessageKind {
        ASSISTANT,
        USER,
        TOOL,
        ERROR,
        META,
        SYSTEM
    }
}
