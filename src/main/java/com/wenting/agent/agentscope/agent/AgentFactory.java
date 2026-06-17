package com.wenting.agent.agentscope.agent;

import com.wenting.agent.agentscope.context.CliConfigurationContext;
import com.wenting.agent.agentscope.prompt.SystemPromptFactory;
import io.agentscope.core.skill.repository.AgentSkillRepository;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.harness.agent.HarnessAgent;
import io.agentscope.harness.agent.memory.compaction.CompactionConfig;

public final class AgentFactory {

    private AgentFactory() {
    }

    public static HarnessAgent build(CliConfigurationContext options) {
        Toolkit toolkit = ToolkitFactory.build(options.sysWorkspace());

        var builder = HarnessAgent.builder()
                .name(options.agentName())
                .sysPrompt(SystemPromptFactory.build(options))
                .model(ModelFactory.build(options))
                .workspace(options.sysWorkspace())
                .toolkit(toolkit)
                .maxIters(100)
                .maxRetries(10)
                .compaction(CompactionConfig.builder()
                        .triggerMessages(options.compactionTrigger())
                        .keepMessages(options.compactionKeep())
                        .build());

        AgentSkillRepository skillRepository = SkillRepositoryFactory.build(options.skillsDir());
        if (skillRepository != null) {
            builder.skillRepository(skillRepository);
        }

        if (options.planMode()) {
            builder.enablePlanMode().planFileDirectory(options.planDirectory());
            if (options.allowShellInPlanMode()) {
                builder.allowShellInPlanMode();
            }
        }

        return builder.build();
    }
}
