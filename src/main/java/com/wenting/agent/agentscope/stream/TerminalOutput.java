package com.wenting.agent.agentscope.stream;

import com.google.api.client.util.Strings;

public final class TerminalOutput {

    private static final String SEPARATOR_LINE = "-".repeat(118);
    private static volatile ChatOutput chatOutput = new StdoutChatOutput();
    private static final ThreadLocal<Integer> TRANSIENT_OUTPUT_DEPTH = ThreadLocal.withInitial(() -> 0);

    private TerminalOutput() {
    }

    public static void bind(ChatOutput output) {
        chatOutput = output == null ? new StdoutChatOutput() : output;
    }

    public static void clear() {
        chatOutput = new StdoutChatOutput();
    }

    public static void println(String text) {
        if (Strings.isNullOrEmpty(text)) {
            return;
        }
        chatOutput.println(text);
    }

    public static void printSeparator() {
        println(SEPARATOR_LINE);
    }

    public static boolean supportsAnsi() {
        return chatOutput.supportsAnsi();
    }

    public static void withTransientOutput(Runnable action) {
        if (action == null) {
            return;
        }
        TRANSIENT_OUTPUT_DEPTH.set(TRANSIENT_OUTPUT_DEPTH.get() + 1);
        try {
            action.run();
        } finally {
            int depth = TRANSIENT_OUTPUT_DEPTH.get() - 1;
            if (depth <= 0) {
                TRANSIENT_OUTPUT_DEPTH.remove();
            } else {
                TRANSIENT_OUTPUT_DEPTH.set(depth);
            }
        }
    }

    public static boolean isTransientOutput() {
        return TRANSIENT_OUTPUT_DEPTH.get() > 0;
    }
}
