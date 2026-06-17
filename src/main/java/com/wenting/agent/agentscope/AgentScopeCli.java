package com.wenting.agent.agentscope;

import com.wenting.agent.agentscope.agent.AgentFactory;
import com.wenting.agent.agentscope.cli.CliOptions;
import com.wenting.agent.agentscope.cli.CliOptionsParser;
import com.wenting.agent.agentscope.cli.UiMode;
import com.wenting.agent.agentscope.context.CliConfigurationContext;
import com.wenting.agent.agentscope.context.CliRuntimeContext;
import com.wenting.agent.agentscope.context.CliSessionContext;
import com.wenting.agent.agentscope.repl.ReplRunner;
import com.wenting.agent.agentscope.stream.TerminalOutput;
import com.wenting.agent.agentscope.ui.TambouiRunner;
import io.agentscope.harness.agent.HarnessAgent;

public final class AgentScopeCli {

    private AgentScopeCli() {
    }

    public static void main(String[] args) {
        CliOptions options = CliOptionsParser.parse(args);
        CliRuntimeContext runtimeContext = CliRuntimeContext.fromOptions(options);
        CliConfigurationContext configurationContext = runtimeContext.configurationContext();
        if (configurationContext.showHelp()) {
            printHelp();
            return;
        }

        try {
            HarnessAgent agent = AgentFactory.build(configurationContext);
//            ChatStreamer.streamAnswer(agent, runtimeContext.singleMessageTurn("在test.txt文件,第三行插入helloworld"));
            if (configurationContext.hasMessage()) {
                ChatStreamer.streamAnswer(agent, runtimeContext.singleMessageTurn(configurationContext.message()));
                return;
            }

            if (options.uiMode() == UiMode.TAMBOUI) {
                TambouiRunner.run(agent, runtimeContext);
                return;
            }
            if (options.uiMode() == UiMode.JLINE) {
                ReplRunner.run(agent, runtimeContext);
                return;
            }
        } catch (Exception ex) {
            System.err.println("CLI startup failed: " + ex.getMessage());
            ex.printStackTrace(System.err);
            System.exit(1);
        }
    }

    public static void printBanner(CliConfigurationContext configurationContext, CliSessionContext sessionContext) {
        System.out.println("AgentScope Chat CLI");
        System.out.println("model     : " + configurationContext.modelId());
        System.out.println("userId    : " + sessionContext.userId());
        System.out.println("sessionId : " + sessionContext.displaySessionId());
        System.out.println("workspace : " + configurationContext.userWorkspace().toAbsolutePath());
        System.out.println("Continuous chat is active for this session. Type /help for commands, /exit to quit.");
    }

    public static void printReplHelp() {
        TerminalOutput.println("/init         Start repository guidance setup flow");
        TerminalOutput.println("/help         Show help");
        TerminalOutput.println("/copy         Copy current conversation to clipboard");
        TerminalOutput.println("/config       Show current model and workspace config");
        TerminalOutput.println("/new          Start a fresh conversation with a new session id");
        TerminalOutput.println("/clear        Start a fresh conversation and keep prior sessions resumable");
        TerminalOutput.println("/resume       List persisted resumable sessions");
        TerminalOutput.println("/resume <id>  Resume a session by number or session id");
        TerminalOutput.println("/session      Show current session id");
        TerminalOutput.println("/session <id> Switch to an existing session id");
        TerminalOutput.println("/subagent     Show active subagents");
        TerminalOutput.println("/subagent list Show active subagents");
        TerminalOutput.println("/verbose      Show verbose stream status");
        TerminalOutput.println("/verbose on   Enable tool and summary stream output");
        TerminalOutput.println("/verbose off  Disable tool and summary stream output");
        TerminalOutput.println("/exit         Exit CLI");
    }

    static void printHelp() {
        System.out.println(
                "Usage:\n"
                        + "  mvn exec:java -Dexec.args=\"--model-name qwen2.5:14b-8k\"\n"
                        + "  mvn exec:java -Dexec.args=\"--model-type openai --model-name gpt-4o-mini --model-url https://api.openai.com/v1 --message hello\"\n"
                        + "\n"
                        + "Interactive mode keeps chatting in one session until you exit.\n"
                        + "\n"
                        + "Options:\n"
                        + "  --config <path>       Config file path, default <sys-workspace>/config.json\n"
                        + "  --model-type <type>   Model provider: ollama, openai, anthropic\n"
                        + "  --model-name <name>   Model name, for example qwen2.5:14b-8k or gpt-4o-mini\n"
                        + "  --model-url <url>     Model base URL\n"
                        + "  --model-apikey <key>  Model API key\n"
                        + "  --message <text>      Run once and exit instead of starting interactive mode\n"
                        + "  --ui <mode>           Interactive UI mode: jline or tamboui, default tamboui\n"
                        + "  --user-id <id>        User id, default current-user\n"
                        + "  --session-id <id>     Session id, optional; generated lazily on first chat turn\n"
                        + "  --sys-workspace <path> System workspace for sessions/config/runtime data\n"
                        + "  --user-workspace <path> User code workspace\n"
                        + "  --skills-dir <path>   Skills directory, default skills; skipped if missing\n"
                        + "  --agent-name <name>   Agent name, default agentscope-cli\n"
                        + "  --system-prompt <txt> System prompt\n"
                        + "  --plan-mode           Enable Plan Mode\n"
                        + "  --allow-shell-in-plan Allow shell tool in Plan Mode\n"
                        + "  --plan-dir <name>     Plan file directory, default plans\n"
                        + "  --compact-trigger <n> Message count that triggers compaction, default 30\n"
                        + "  --compact-keep <n>    Messages kept after compaction, default 10\n"
                        + "  --verbose-stream      Show tool and summary events while streaming\n"
                        + "  --help                Show help\n"
                        + "\n"
                        + "Config file example:\n"
                        + "  {\n"
                        + "    \"model\": {\n"
                        + "      \"type\": \"ollama\",\n"
                        + "      \"name\": \"qwen2.5:14b-8k\",\n"
                        + "      \"url\": \"http://127.0.0.1:11434\",\n"
                        + "      \"apiKey\": \"\"\n"
                        + "    }\n"
                        + "  }"
        );
    }
}
