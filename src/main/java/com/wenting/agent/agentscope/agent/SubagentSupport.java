package com.wenting.agent.agentscope.agent;

import com.wenting.agent.agentscope.utils.ReflectUtil;
import io.agentscope.harness.agent.HarnessAgent;
import io.agentscope.harness.agent.middleware.DynamicSubagentsMiddleware;
import io.agentscope.harness.agent.middleware.SubagentsMiddleware;
import io.agentscope.harness.agent.tool.AgentSpawnTool;

import java.util.Objects;
import java.util.Optional;

public final class SubagentSupport {

    private static final String SUBAGENT_MIDDLEWARE_FIELD = "subagentMiddleware";

    private SubagentSupport() {
    }

    public static Optional<AgentSpawnTool> findAgentSpawnTool(HarnessAgent agent) {
        Objects.requireNonNull(agent, "agent");

        Object middleware = ReflectUtil.getFieldValue(agent, SUBAGENT_MIDDLEWARE_FIELD);
        if (middleware instanceof DynamicSubagentsMiddleware dynamicMiddleware) {
            return dynamicMiddleware.getTools().stream()
                    .filter(AgentSpawnTool.class::isInstance)
                    .map(AgentSpawnTool.class::cast)
                    .findFirst();
        }
        if (middleware instanceof SubagentsMiddleware staticMiddleware) {
            return staticMiddleware.getTools().stream()
                    .filter(AgentSpawnTool.class::isInstance)
                    .map(AgentSpawnTool.class::cast)
                    .findFirst();
        }
        return Optional.empty();
    }

    public static String listActiveSubagents(HarnessAgent agent) {
        return findAgentSpawnTool(agent)
                .map(AgentSpawnTool::agentList)
                .orElse("AgentSpawnTool not available.");
    }
}
