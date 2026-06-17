package com.wenting.agent.agentscope.prompt;

import com.wenting.agent.agentscope.context.CliConfigurationContext;

import java.util.ArrayList;
import java.util.List;

public final class SystemPromptFactory {

    private SystemPromptFactory() {
    }

    public static String build(CliConfigurationContext options) {
        if (options.customSystemPrompt()) {
            return options.systemPrompt();
        }

        List<SystemPromptSection> sections = new ArrayList<>();
        sections.addAll(DefaultStaticSystemPromptBuilder.sections());
        sections.addAll(DynamicSystemPromptBuilder.sections(options));
        return sections.stream()
                .map(SystemPromptSection::render)
                .reduce((left, right) -> left + "\n\n" + right)
                .orElse("");
    }
}
