package com.wenting.agent.agentscope.repl;

import java.util.List;

public final class ChatInputController {

    private static final List<String> COMMANDS = List.of(
            "/init",
            "/help",
            "/copy",
            "/config",
            "/new",
            "/clear",
            "/resume",
            "/session",
            "/subagent",
            "/subagent list",
            "/verbose",
            "/verbose on",
            "/verbose off",
            "/exit"
    );

    private ChatInputController() {
    }

    public static List<String> commands() {
        return COMMANDS;
    }
}
