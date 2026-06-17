package com.wenting.agent.agentscope.ui;

import com.wenting.agent.agentscope.context.CliRuntimeContext;
import io.agentscope.harness.agent.HarnessAgent;

public final class TambouiRunner {

    private TambouiRunner() {
    }

    public static void run(HarnessAgent agent, CliRuntimeContext runtimeContext) throws Exception {
        new TambouiChatApp(agent, runtimeContext).run();
    }
}
