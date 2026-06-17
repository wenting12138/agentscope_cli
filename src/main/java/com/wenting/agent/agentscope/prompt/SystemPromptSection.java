package com.wenting.agent.agentscope.prompt;

public record SystemPromptSection(String title, String body) {

    public String render() {
        return "# " + title + "\n" + body.trim();
    }
}
