package com.wenting.agent.agentscope.repl.command;

import com.wenting.agent.agentscope.repl.ReplContext;

public interface ReplCommandHandler {

    boolean matches(String input);

    void handle(String input, ReplContext context);
}
