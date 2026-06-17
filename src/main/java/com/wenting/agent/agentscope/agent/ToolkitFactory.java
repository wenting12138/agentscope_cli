package com.wenting.agent.agentscope.agent;

import com.wenting.agent.agentscope.agent.tool.GrepTool;
import com.wenting.agent.agentscope.agent.tool.LineEditTool;
import com.wenting.agent.agentscope.agent.tool.ReadFileTool;
import com.wenting.agent.agentscope.agent.tool.WriteFileTool;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.core.tool.builtin.TodoTools;
import io.agentscope.core.tool.coding.ShellCommandTool;

import java.nio.file.Path;

public final class ToolkitFactory {

    private ToolkitFactory() {
    }

    public static Toolkit build(Path workspace) {
        Toolkit toolkit = new Toolkit();
        toolkit.registerTool(new TodoTools());
        toolkit.registerTool(new ReadFileTool());
        toolkit.registerTool(new WriteFileTool());
        toolkit.registerTool(new LineEditTool(workspace));
        toolkit.registerTool(new GrepTool(workspace));
        toolkit.registerTool(new ShellCommandTool());
        return toolkit;
    }
}
