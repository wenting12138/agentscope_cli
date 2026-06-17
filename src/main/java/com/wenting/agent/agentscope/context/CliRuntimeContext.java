package com.wenting.agent.agentscope.context;

import com.wenting.agent.agentscope.cli.CliOptions;
import com.wenting.agent.agentscope.config.ModelConfig;
import com.wenting.agent.agentscope.config.ModelProviderType;

public final class CliRuntimeContext {

    private final CliConfigurationContext configurationContext;
    private final CliSessionContext sessionContext;
    private final CliStreamContext streamContext;

    private CliRuntimeContext(
            CliConfigurationContext configurationContext,
            CliSessionContext sessionContext,
            CliStreamContext streamContext
    ) {
        this.configurationContext = configurationContext;
        this.sessionContext = sessionContext;
        this.streamContext = streamContext;
    }

    public static CliRuntimeContext fromOptions(CliOptions options) {
        CliConfigurationContext configurationContext = new CliConfigurationContext(
                options.showHelp(),
                options.planMode(),
                options.allowShellInPlanMode(),
                options.customSystemPrompt(),
                new ModelConfig(
                        ModelProviderType.parse(options.modelType()),
                        options.modelName(),
                        options.modelUrl(),
                        options.modelApiKey()
                ),
                options.message(),
                options.userId(),
                options.configFile(),
                options.sysWorkspace(),
                options.userWorkspace(),
                options.skillsDir(),
                options.agentName(),
                options.systemPrompt(),
                options.planDirectory(),
                options.compactionTrigger(),
                options.compactionKeep()
        );
        CliSessionStore sessionStore = new CliSessionStore(options.sysWorkspace(), options.userWorkspace(), options.userId());
        CliSessionContext sessionContext = new CliSessionContext(
                options.userId(),
                options.userWorkspace(),
                options.sessionId(),
                sessionStore
        );
        CliStreamContext streamContext = new CliStreamContext(options.verboseStream());
        return new CliRuntimeContext(configurationContext, sessionContext, streamContext);
    }

    public CliConfigurationContext configurationContext() {
        return configurationContext;
    }

    public CliSessionContext sessionContext() {
        return sessionContext;
    }

    public CliStreamContext streamContext() {
        return streamContext;
    }

    public CliTurnContext turn(String input, InputMode inputMode, QuerySource querySource) {
        return new CliTurnContext(sessionContext, streamContext, RequestContext.from(input, inputMode, querySource));
    }

    public CliTurnContext replTurn(String input) {
        return turn(input, InputMode.USER_PROMPT, QuerySource.REPL_MAIN);
    }

    public CliTurnContext singleMessageTurn(String input) {
        return turn(input, InputMode.SINGLE_MESSAGE, QuerySource.CLI_SINGLE_MESSAGE);
    }

    public CliTurnContext slashCommandTurn(String input) {
        return turn(input, InputMode.SLASH_COMMAND, QuerySource.REPL_COMMAND);
    }
}
