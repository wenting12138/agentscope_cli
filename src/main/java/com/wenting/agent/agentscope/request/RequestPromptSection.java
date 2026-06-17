package com.wenting.agent.agentscope.request;

public record RequestPromptSection(String title, String body) {

    public String render() {
        return "[" + title + "]\n" + body.trim();
    }
}
