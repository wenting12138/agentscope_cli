package com.wenting.agent.agentscope.stream;

public final class AssistantTextPrinter {

    private final TerminalMarkdownRenderer markdownRenderer = new TerminalMarkdownRenderer();
    private final StringBuilder lineBuffer = new StringBuilder();

    public void printDelta(String delta) {
        if (delta == null || delta.isEmpty()) {
            return;
        }
        lineBuffer.append(delta);
        flushCompleteLines();
    }

    public void finish() {
        if (lineBuffer.isEmpty()) {
            return;
        }
        TerminalOutput.println(renderLine(lineBuffer.toString()));
        lineBuffer.setLength(0);
    }

    private void flushCompleteLines() {
        int newlineIndex = findNewline();
        while (newlineIndex >= 0) {
            char newlineChar = lineBuffer.charAt(newlineIndex);
            String line = lineBuffer.substring(0, newlineIndex);
            TerminalOutput.println(renderLine(line));
            lineBuffer.delete(0, newlineIndex + 1);
            if (!lineBuffer.isEmpty()
                    && ((newlineChar == '\r' && lineBuffer.charAt(0) == '\n')
                    || (newlineChar == '\n' && lineBuffer.charAt(0) == '\r'))) {
                lineBuffer.deleteCharAt(0);
            }
            newlineIndex = findNewline();
        }
    }

    private int findNewline() {
        for (int i = 0; i < lineBuffer.length(); i++) {
            char ch = lineBuffer.charAt(i);
            if (ch == '\n' || ch == '\r') {
                return i;
            }
        }
        return -1;
    }

    private String renderLine(String line) {
        if (!TerminalOutput.supportsAnsi()) {
            return line;
        }
        return markdownRenderer.renderLine(line);
    }
}
