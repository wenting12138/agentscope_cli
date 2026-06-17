package com.wenting.agent.agentscope.prompt;

import com.wenting.agent.agentscope.context.CliConfigurationContext;

import java.util.ArrayList;
import java.util.List;

public final class DynamicSystemPromptBuilder {

    private DynamicSystemPromptBuilder() {
    }

    public static List<SystemPromptSection> sections(CliConfigurationContext options) {
        List<SystemPromptSection> sections = new ArrayList<>();
        sections.add(new SystemPromptSection(
                "Environment",
                """
                System workspace: %s
                User workspace: %s
                Model: %s
                Agent name: %s
                Skills directory: %s

                System workspace is for AgentScope runtime data such as sessions, state, logs, plans, and internal storage.
                User workspace is the actual project/code workspace the user wants you to inspect and modify.

                Unless the user explicitly asks you to inspect or manage AgentScope internal data, treat the user workspace as the default target for reading, searching, creating, and editing files.
                Do not confuse the system workspace with the user's code repository.
                When you describe file changes, commands, or verification results, refer to files under the user workspace unless the task is specifically about runtime or session storage.
                """.formatted(
                        options.sysWorkspace().toAbsolutePath(),
                        options.userWorkspace().toAbsolutePath(),
                        options.modelId(),
                        options.agentName(),
                        options.skillsDir()
                )
        ));
        sections.add(new SystemPromptSection(
                "Session Policy",
                """
                Plan mode: %s
                Shell allowed in plan mode: %s
                Compaction trigger: %d messages
                Compaction keep: %d messages
                """.formatted(
                        options.planMode() ? "enabled" : "disabled",
                        options.allowShellInPlanMode() ? "enabled" : "disabled",
                        options.compactionTrigger(),
                        options.compactionKeep()
                )
        ));
        return sections;
    }
}
