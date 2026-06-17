package com.wenting.agent.agentscope.cli;

import com.wenting.agent.agentscope.config.CliConfigFile;
import com.wenting.agent.agentscope.config.CliConfigFileStore;

import java.nio.file.Path;
import java.nio.file.Paths;

public final class CliOptionsParser {

    private CliOptionsParser() {
    }

    public static CliOptions parse(String[] args) {
        boolean showHelp = false;
        boolean planMode = true;
        boolean allowShellInPlanMode = false;
        boolean customSystemPrompt = false;
        boolean verboseStream = CliDefaults.DEFAULT_VERBOSE_STREAM;
        UiMode uiMode = UiMode.TAMBOUI;
        String modelType = null;
        String modelName = null;
        String modelUrl = null;
        String modelApiKey = null;
        String message = null;
        String userId = CliDefaults.DEFAULT_USER_ID;
        String sessionId = null;
        Path sysWorkspace = Paths.get(System.getProperty("user.home"))
                .resolve(".agentscope/workspace");
        Path userWorkspace = Paths.get(System.getProperty("user.dir"));
        Path configFile = null;
        String skillsDir = CliDefaults.DEFAULT_SKILLS_DIR;
        String agentName = CliDefaults.DEFAULT_NAME;
        String systemPrompt = CliDefaults.DEFAULT_PROMPT;
        String planDirectory = CliDefaults.DEFAULT_PLAN_DIR;
        int compactionTrigger = CliDefaults.DEFAULT_COMPACTION_TRIGGER;
        int compactionKeep = CliDefaults.DEFAULT_COMPACTION_KEEP;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "--help" -> showHelp = true;
                case "--plan-mode" -> planMode = true;
                case "--allow-shell-in-plan" -> allowShellInPlanMode = true;
                case "--verbose-stream" -> verboseStream = true;
                case "--ui" -> uiMode = UiMode.parse(requireValue(args, ++i, arg));
                case "--model", "--model-name" -> modelName = requireValue(args, ++i, arg);
                case "--model-type" -> modelType = requireValue(args, ++i, arg);
                case "--model-url", "--baseUrl" -> modelUrl = requireValue(args, ++i, arg);
                case "--model-apikey", "--api-key" -> modelApiKey = requireValue(args, ++i, arg);
                case "--message" -> message = requireValue(args, ++i, arg);
                case "--user-id" -> userId = requireValue(args, ++i, arg);
                case "--session-id" -> sessionId = requireValue(args, ++i, arg);
                case "--config" -> configFile = Paths.get(requireValue(args, ++i, arg));
                case "--sys-workspace" -> sysWorkspace = Paths.get(requireValue(args, ++i, arg));
                case "--user-workspace" -> userWorkspace = Paths.get(requireValue(args, ++i, arg));
                case "--skills-dir" -> skillsDir = requireValue(args, ++i, arg);
                case "--agent-name" -> agentName = requireValue(args, ++i, arg);
                case "--system-prompt" -> {
                    systemPrompt = requireValue(args, ++i, arg);
                    customSystemPrompt = true;
                }
                case "--plan-dir" -> planDirectory = requireValue(args, ++i, arg);
                case "--compact-trigger" -> compactionTrigger = parseInt(requireValue(args, ++i, arg), arg);
                case "--compact-keep" -> compactionKeep = parseInt(requireValue(args, ++i, arg), arg);
                default -> throw new IllegalArgumentException("Unknown argument: " + arg);
            }
        }

        Path resolvedConfigFile = configFile != null ? configFile : sysWorkspace.resolve("config.json");
        CliConfigFile cliConfigFile = CliConfigFileStore.load(resolvedConfigFile);

        return new CliOptions(
                showHelp,
                planMode,
                allowShellInPlanMode,
                customSystemPrompt,
                uiMode,
                valueOrDefault(modelType, cliConfigFile.model().type().name().toLowerCase()),
                valueOrDefault(modelName, cliConfigFile.model().name()),
                valueOrDefault(modelUrl, cliConfigFile.model().url()),
                valueOrDefault(modelApiKey, cliConfigFile.model().apiKey()),
                message,
                userId,
                sessionId,
                resolvedConfigFile,
                sysWorkspace,
                userWorkspace,
                skillsDir,
                agentName,
                systemPrompt,
                planDirectory,
                compactionTrigger,
                compactionKeep,
                verboseStream
        );
    }

    private static String requireValue(String[] args, int index, String flag) {
        if (index >= args.length) {
            throw new IllegalArgumentException("Missing value for argument: " + flag);
        }
        return args[index];
    }

    private static String valueOrDefault(String overrideValue, String configValue) {
        return overrideValue == null || overrideValue.isBlank() ? configValue : overrideValue;
    }

    private static int parseInt(String value, String flag) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Argument must be an integer: " + flag + "=" + value, ex);
        }
    }
}
