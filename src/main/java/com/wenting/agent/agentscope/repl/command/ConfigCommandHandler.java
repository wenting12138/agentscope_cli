package com.wenting.agent.agentscope.repl.command;

import com.wenting.agent.agentscope.context.CliConfigurationContext;
import com.wenting.agent.agentscope.repl.ReplContext;
import com.wenting.agent.agentscope.stream.TerminalOutput;

public final class ConfigCommandHandler implements ReplCommandHandler {

    private static final String COMMAND = "/config";

    @Override
    public boolean matches(String input) {
        return COMMAND.equalsIgnoreCase(input);
    }

    @Override
    public void handle(String input, ReplContext context) {
        CliConfigurationContext configurationContext = context.runtimeContext().configurationContext();
        TerminalOutput.println("Config file   : " + configurationContext.configFile().toAbsolutePath());
        TerminalOutput.println("Model type    : " + configurationContext.model().type().name().toLowerCase());
        TerminalOutput.println("Model name    : " + configurationContext.modelId());
        TerminalOutput.println("Model url     : " + configurationContext.baseUrl());
        TerminalOutput.println("Api key       : " + maskApiKey(configurationContext.model().apiKey()));
        TerminalOutput.println("Sys workspace : " + configurationContext.sysWorkspace().toAbsolutePath());
        TerminalOutput.println("User workspace: " + configurationContext.userWorkspace().toAbsolutePath());
    }

    private String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return "(empty)";
        }
        return "(set, " + apiKey.length() + " chars)";
    }
}
