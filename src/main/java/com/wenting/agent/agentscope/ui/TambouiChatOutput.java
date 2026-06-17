package com.wenting.agent.agentscope.ui;

import com.wenting.agent.agentscope.stream.ChatOutput;
import com.wenting.agent.agentscope.stream.TerminalOutput;
import dev.tamboui.toolkit.app.ToolkitRunner;

import java.util.function.Consumer;

public final class TambouiChatOutput implements ChatOutput {

    private final ToolkitRunner runner;
    private final Consumer<OutputLine> lineConsumer;

    public TambouiChatOutput(ToolkitRunner runner, Consumer<OutputLine> lineConsumer) {
        this.runner = runner;
        this.lineConsumer = lineConsumer;
    }

    @Override
    public void println(String text) {
        String value = text == null ? "" : text;
        boolean transientOutput = TerminalOutput.isTransientOutput();
        Runnable action = () -> emitLines(value, transientOutput);
        if (runner.isRenderThread()) {
            action.run();
            return;
        }
        runner.runOnRenderThread(action);
    }

    @Override
    public boolean supportsAnsi() {
        return false;
    }

    private void emitLines(String text, boolean transientOutput) {
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        String[] parts = normalized.split("\n", -1);
        for (String part : parts) {
            lineConsumer.accept(new OutputLine(part, transientOutput));
        }
    }
}
