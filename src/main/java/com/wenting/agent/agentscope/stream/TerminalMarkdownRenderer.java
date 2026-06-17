package com.wenting.agent.agentscope.stream;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TerminalMarkdownRenderer {

    private static final Pattern HEADING_PATTERN = Pattern.compile("^(#{1,6})\\s+(.*)$");
    private static final Pattern BOLD_PATTERN = Pattern.compile("\\*\\*(.+?)\\*\\*");
    private static final Pattern INLINE_CODE_PATTERN = Pattern.compile("`([^`]+)`");
    private boolean codeBlock;

    public String renderLine(String line) {
        String normalized = line == null ? "" : line;
        String trimmed = normalized.trim();

        if (trimmed.startsWith("```")) {
            codeBlock = !codeBlock;
            return TerminalAnsi.CYAN + normalized + TerminalAnsi.RESET;
        }
        if (codeBlock) {
            return TerminalAnsi.GREEN + normalized + TerminalAnsi.RESET;
        }

        Matcher headingMatcher = HEADING_PATTERN.matcher(normalized);
        if (headingMatcher.matches()) {
            String hashes = headingMatcher.group(1);
            String content = renderInline(headingMatcher.group(2));
            if (hashes.length() <= 2) {
                return TerminalAnsi.BOLD + TerminalAnsi.UNDERLINE + content + TerminalAnsi.RESET;
            }
            return TerminalAnsi.BOLD + content + TerminalAnsi.RESET;
        }

        if (normalized.startsWith("- ") || normalized.startsWith("* ")) {
            return "* " + renderInline(normalized.substring(2));
        }
        if (normalized.startsWith("> ")) {
            return TerminalAnsi.DIM + "| " + renderInline(normalized.substring(2)) + TerminalAnsi.RESET;
        }

        return renderInline(normalized);
    }

    private String renderInline(String text) {
        String rendered = replaceAll(text, BOLD_PATTERN, TerminalAnsi.BOLD + "$1" + TerminalAnsi.RESET);
        return replaceAll(rendered, INLINE_CODE_PATTERN, TerminalAnsi.YELLOW + "$1" + TerminalAnsi.RESET);
    }

    private String replaceAll(String input, Pattern pattern, String replacement) {
        Matcher matcher = pattern.matcher(input);
        return matcher.replaceAll(replacement);
    }
}
