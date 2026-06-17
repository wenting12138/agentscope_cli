package com.wenting.agent.agentscope.ui.page;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.wenting.agent.agentscope.context.CliChatMessage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public final class TambouiMarkupSupport {

    private static final String USER_BG = "#343434";
    private static final String RED_BG = "#5b1d1d";
    private static final String GREEN_BG = "#1f4d2c";
    private static final String YELLOW_BG = "#5a4817";
    private static final String BLUE_BG = "#1d3f5b";
    private static final String GRAY_BG = "#464646";
    private static final int USER_BUBBLE_WIDTH = 124;
    private static final int DIFF_LINE_WIDTH = 124;
    private static final int TODO_CARD_WIDTH = 124;
    private static final int EDIT_CONTEXT_LINES = 2;

    private static final String SYSTEM_INTRO = """
[cyan bold]   ___              __  _____
  / _ |___ ____/ /_/ ___/______  ___  ___
 / __ / _ `/ _  / /\\__ \\/ __/ _ \\/ _ \\/ -_)
/_/ |_\\_, /\\_,_/ /____/\\__/\\___/ .__/\\__/ 
      /_/                     /_/[/]

[bold]AgentScope[/]

[dim]Welcome to AgentScope.[/]

[dim]This session keeps the same runtime context until you switch or reset it.[/]

[dim]Use /help for commands, /new for a fresh session, /subagent to inspect child agents.[/]
""";

    private TambouiMarkupSupport() {
    }

    static String renderChatMessage(CliChatMessage message) {
        return renderChatMessage(message, 0);
    }

    static String renderChatMessage(CliChatMessage message, int pastedTextIndex) {
        String rendered = switch (message.kind()) {
            case USER -> renderUserMessage(message.content(), pastedTextIndex);
            case TOOL -> renderStoredToolMessage(message.content());
            case ERROR -> "[bold red]Error:[/] " + escapeMarkup(message.content());
            case META -> "[dim]" + escapeMarkup(message.content()) + "[/]";
            case SYSTEM -> SYSTEM_INTRO;
            case ASSISTANT -> renderAssistantMessage(message.content());
        };
        if (message.kind() == CliChatMessage.MessageKind.USER
                || message.kind() == CliChatMessage.MessageKind.SYSTEM) {
            return rendered;
        }
        return rendered;
    }

    private static String prefixMessage(String content) {
        if (content == null || content.isEmpty()) {
            return "[white]●[/]";
        }
        List<String> lines = splitLines(content);
        if (lines.isEmpty()) {
            return "[white]●[/]";
        }
        StringBuilder builder = new StringBuilder();
        builder.append("[white]●[/] ").append(lines.get(0));
        for (int i = 1; i < lines.size(); i++) {
            builder.append('\n').append("  ").append(lines.get(i));
        }
        return builder.toString();
    }

    private static String renderAssistantMessage(String content) {
        List<String> lines = splitLines(content == null ? "" : content);
        StringBuilder builder = new StringBuilder();
        boolean inCodeBlock = false;
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                builder.append('\n');
            }
            String line = lines.get(i);
            String trimmed = line.trim();
            if (trimmed.startsWith("```")) {
                inCodeBlock = !inCodeBlock;
                continue;
            }
            if (inCodeBlock) {
                builder.append("[white]").append(escapeMarkup(line)).append("[/]");
                continue;
            }
            builder.append(renderAssistantMarkdownLine(line));
        }
        return builder.toString();
    }

    private static String renderAssistantMarkdownLine(String line) {
        if (line == null || line.isEmpty()) {
            return "";
        }
        if (line.startsWith("### ")) {
            return "[bold white]" + renderAssistantInlineMarkdown(line.substring(4)) + "[/]";
        }
        if (line.startsWith("## ")) {
            return "[bold white]" + renderAssistantInlineMarkdown(line.substring(3)) + "[/]";
        }
        if (line.startsWith("# ")) {
            return "[bold white]" + renderAssistantInlineMarkdown(line.substring(2)) + "[/]";
        }
        if (line.startsWith("> ")) {
            return "[dim]|[/] " + renderAssistantInlineMarkdown(line.substring(2));
        }
        if (line.startsWith("- ") || line.startsWith("* ")) {
            return "[dim]●[/] " + renderAssistantInlineMarkdown(line.substring(2));
        }
        if (isOrderedListLine(line)) {
            int dotIndex = line.indexOf(". ");
            return "[dim]" + escapeMarkup(line.substring(0, dotIndex + 1)) + "[/] "
                    + renderAssistantInlineMarkdown(line.substring(dotIndex + 2));
        }
        if (isRuleLine(line.trim())) {
            return "[dim]------------------------------------------------------------[/]";
        }
        return renderAssistantInlineMarkdown(line);
    }

    private static boolean isOrderedListLine(String line) {
        int dotIndex = line.indexOf(". ");
        if (dotIndex <= 0) {
            return false;
        }
        for (int i = 0; i < dotIndex; i++) {
            if (!Character.isDigit(line.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isRuleLine(String line) {
        if (line.length() < 3) {
            return false;
        }
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch != '-' && ch != '_') {
                return false;
            }
        }
        return true;
    }

    private static String renderAssistantInlineMarkdown(String text) {
        StringBuilder builder = new StringBuilder();
        boolean bold = false;
        boolean code = false;
        for (int i = 0; i < text.length(); i++) {
            if (!code && i + 1 < text.length() && text.charAt(i) == '*' && text.charAt(i + 1) == '*') {
                builder.append(bold ? "[/]" : "[bold]");
                bold = !bold;
                i++;
                continue;
            }
            if (text.charAt(i) == '`') {
                builder.append(code ? "[/]" : "[cyan]");
                code = !code;
                continue;
            }
            builder.append(escapeMarkup(String.valueOf(text.charAt(i))));
        }
        if (code || bold) {
            builder.append("[/]");
        }
        return builder.toString();
    }

    private static String renderUserMessage(String content, int pastedTextIndex) {
        if (pastedTextIndex > 0 && isLargePastedText(content)) {
            return renderCollapsedUserPaste(content, pastedTextIndex);
        }
        List<String> lines = splitLines(content == null ? "" : content);
        if (lines.isEmpty()) {
            lines = List.of("");
        }
        StringBuilder builder = new StringBuilder();
        builder.append(renderUserBubbleBlankLine());
        for (int i = 0; i < lines.size(); i++) {
            String prefix = i == 0 ? "> " : "  ";
            if (i > 0) {
                builder.append('\n');
            }
            builder.append(renderUserBubbleContentLine(prefix, lines.get(i)));
        }
        builder.append('\n').append(renderUserBubbleBlankLine());
        return builder.toString();
    }

    private static String renderCollapsedUserPaste(String content, int pastedTextIndex) {
        String summary = buildPastedTextSummary(content, pastedTextIndex);
        return renderUserMessage(summary, 0);
    }

    private static String renderUserBubbleBlankLine() {
        return "[white on " + USER_BG + "]" + padRight("  ", USER_BUBBLE_WIDTH) + "[/]";
    }

    private static String renderUserBubbleContentLine(String prefix, String content) {
        String bubbleLine = "  " + prefix + nullSafeText(content) + "  ";
        return "[white on " + USER_BG + "]" + escapeMarkup(padRight(bubbleLine, USER_BUBBLE_WIDTH)) + "[/]";
    }

    static boolean isLargePastedText(String content) {
        return content != null && (content.length() > 20 || content.contains("\n") || content.contains("\r"));
    }

    private static String buildPastedTextSummary(String content, int pastedTextIndex) {
        int sequence = pastedTextIndex <= 0 ? 1 : pastedTextIndex;
        List<String> lines = splitLines(content);
        if (lines.size() > 1) {
            return "[Pasted text #" + sequence + " +" + (lines.size() - 1) + " lines]";
        }
        int extraChars = Math.max(0, content.length() - 20);
        if (extraChars > 0) {
            return "[Pasted text #" + sequence + " +" + extraChars + " chars]";
        }
        return "[Pasted text #" + sequence + "]";
    }

    public static String renderToolMessage(Path workspace, String content) {
        if (content == null || content.isBlank()) {
            return "[yellow]Tool:[/]";
        }
        if (content.startsWith("[tool] edit_file_lines")) {
            return renderLineEditTool(workspace, content);
        }
        if (content.startsWith("[tool] edit_file")) {
            return renderEditFileTool(workspace, content);
        }
        if (content.startsWith("[tool] todo_write")) {
            return renderTodoWriteTool(content);
        }
        if (content.startsWith("[tool] grep_files")) {
            return renderGrepFilesTool(content);
        }
        if (content.startsWith("[tool] view_text_file")) {
            return renderViewTextFileTool(content);
        }
        if (content.startsWith("[tool] list_directory")) {
            return renderListDirectoryTool(content);
        }
        if (content.startsWith("[tool] list_files")) {
            return renderListFilesTool(content);
        }
        if (content.startsWith("[tool] execute_shell_command")) {
            return renderExecuteShellCommandTool(content);
        }
        if (content.startsWith("[tool] execute")) {
            return renderExecuteTool(content);
        }
        if (content.startsWith("[tool] write_text_file")) {
            return renderWriteTextFileTool(workspace, content);
        }
        return "[yellow]Tool:[/] " + escapeMarkup(content);
    }

    private static String renderStoredToolMessage(String content) {
        if (content == null || content.isBlank()) {
            return "[yellow]Tool:[/]";
        }
        String restoredToolPayload = restoreEscapedToolPayload(content);
        if (restoredToolPayload != null) {
            return renderToolMessage(null, restoredToolPayload);
        }
        if (content.startsWith("[tool]")) {
            return renderToolMessage(null, content);
        }
        return content;
    }

    private static String renderLineEditTool(Path workspace, String content) {
        try {
            int jsonStart = content.indexOf('{');
            if (jsonStart < 0) {
                return "[yellow]Tool:[/] " + escapeMarkup(content);
            }
            JSONObject arguments = JSON.parseObject(content.substring(jsonStart));
            String filePath = arguments.getString("file_path");
            String operation = arguments.getString("operation");
            Integer startLine = arguments.getInteger("start_line");
            Integer endLine = arguments.getInteger("end_line");
            String newContent = arguments.getString("new_content");
            Path targetPath = resolvePath(workspace, filePath);
            List<String> originalLines = readExistingLines(targetPath);
            List<String> replacementLines = splitLines(newContent);

            StringBuilder builder = new StringBuilder();
            appendEditToolHeader(
                    builder,
                    "Edited",
                    filePath,
                    replacementLines.size(),
                    Math.max(0, (endLine == null ? (startLine == null ? 1 : startLine) : endLine) - (startLine == null ? 1 : startLine) + 1),
                    displayOperation(operation) + " " + displayLineRange(startLine, endLine)
            );
            appendLineEditDiff(builder, operation, startLine, endLine, originalLines, replacementLines);
            return builder.toString();
        } catch (Exception ignored) {
            return "[yellow]Tool:[/] " + escapeMarkup(content);
        }
    }

    private static String renderEditFileTool(Path workspace, String content) {
        try {
            int jsonStart = content.indexOf('{');
            if (jsonStart < 0) {
                return "[yellow]Tool:[/] " + escapeMarkup(content);
            }
            JSONObject arguments = JSON.parseObject(content.substring(jsonStart));
            String filePath = firstNonBlank(
                    arguments.getString("file_path"),
                    arguments.getString("path")
            );
            String oldText = firstNonBlank(
                    arguments.getString("old_string"),
                    arguments.getString("oldText")
            );
            String newText = firstNonBlank(
                    arguments.getString("new_string"),
                    arguments.getString("newText")
            );

            Path targetPath = resolvePath(workspace, filePath);
            List<String> beforeLines = !splitLines(oldText).isEmpty()
                    ? splitLines(oldText)
                    : readExistingLines(targetPath);
            List<String> afterLines = splitLines(newText);

            StringBuilder builder = new StringBuilder();
            appendEditToolHeader(builder, "Edited", filePath, afterLines.size(), beforeLines.size(), null);
            appendChangeSet(builder, beforeLines, 1, afterLines, 1);
            return builder.toString();
        } catch (Exception ignored) {
            return "[yellow]Tool:[/] " + escapeMarkup(content);
        }
    }

    private static String renderWriteTextFileTool(Path workspace, String content) {
        try {
            int jsonStart = content.indexOf('{');
            if (jsonStart < 0) {
                return "[yellow]Tool:[/] " + escapeMarkup(content);
            }
            JSONObject arguments = JSON.parseObject(content.substring(jsonStart));
            String filePath = firstNonBlank(
                    arguments.getString("file_path"),
                    arguments.getString("path")
            );
            String text = firstNonBlank(
                    arguments.getString("content"),
                    arguments.getString("text")
            );
            Path targetPath = resolvePath(workspace, filePath);
            List<String> beforeLines = readExistingLines(targetPath);
            List<String> afterLines = splitLines(text);

            StringBuilder builder = new StringBuilder();
            appendEditToolHeader(builder, "Rewrote", filePath, afterLines.size(), beforeLines.size(), "entire file overwrite");
            appendChangeSet(builder, beforeLines, 1, afterLines, 1);
            return builder.toString();
        } catch (Exception ignored) {
            return "[yellow]Tool:[/] " + escapeMarkup(content);
        }
    }

    private static String renderTodoWriteTool(String content) {
        try {
            int jsonStart = content.indexOf('{');
            if (jsonStart < 0) {
                return "[yellow]Tool:[/] " + escapeMarkup(content);
            }
            JSONObject arguments = JSON.parseObject(content.substring(jsonStart));
            JSONArray todos = arguments.getJSONArray("todos");
            if (todos == null || todos.isEmpty()) {
                return "[yellow]Tool:[/] [bold]todo_write[/] [dim](empty)[/]";
            }
            StringBuilder builder = new StringBuilder();
            builder.append("[yellow]Tool:[/] [bold]todo_write[/]");
            for (int i = 0; i < todos.size(); i++) {
                JSONObject todo = todos.getJSONObject(i);
                if (todo == null) {
                    continue;
                }
                appendTodoCard(builder, i + 1, todo);
            }
            return builder.toString();
        } catch (Exception ignored) {
            return "[yellow]Tool:[/] " + escapeMarkup(content);
        }
    }

    private static String renderGrepFilesTool(String content) {
        try {
            JSONObject arguments = parseToolArguments(content);
            String path = firstNonBlank(arguments.getString("path"), ".");

            StringBuilder builder = new StringBuilder();
            builder.append("[yellow]Tool:[/] [bold]grep_files[/]");
            builder.append("\n  [cyan]").append(escapeMarkup(nullSafe(path))).append("[/]");
            return builder.toString();
        } catch (Exception ignored) {
            return "[yellow]Tool:[/] " + escapeMarkup(content);
        }
    }

    private static String renderViewTextFileTool(String content) {
        try {
            JSONObject arguments = parseToolArguments(content);
            String filePath = firstNonBlank(arguments.getString("file_path"), arguments.getString("path"));
            String ranges = arguments.getString("ranges");

            StringBuilder builder = new StringBuilder();
            builder.append("[yellow]Tool:[/] [bold]view_text_file[/]");
            builder.append("\n  [cyan]").append(escapeMarkup(nullSafe(filePath))).append("[/]");
            return builder.toString();
        } catch (Exception ignored) {
            return "[yellow]Tool:[/] " + escapeMarkup(content);
        }
    }

    private static String renderListDirectoryTool(String content) {
        try {
            JSONObject arguments = parseToolArguments(content);
            String dirPath = firstNonBlank(arguments.getString("dir_path"), arguments.getString("path"));

            StringBuilder builder = new StringBuilder();
            builder.append("[yellow]Tool:[/] [bold]list_directory[/]");
            builder.append("\n  [cyan]").append(escapeMarkup(nullSafe(dirPath))).append("[/]");
            return builder.toString();
        } catch (Exception ignored) {
            return "[yellow]Tool:[/] " + escapeMarkup(content);
        }
    }

    private static String renderListFilesTool(String content) {
        try {
            JSONObject arguments = parseToolArguments(content);
            String path = firstNonBlank(arguments.getString("path"), arguments.getString("dir_path"));

            StringBuilder builder = new StringBuilder();
            builder.append("[yellow]Tool:[/] [bold]list_files[/]");
            builder.append("\n  [cyan]").append(escapeMarkup(nullSafe(path))).append("[/]");
            return builder.toString();
        } catch (Exception ignored) {
            return "[yellow]Tool:[/] " + escapeMarkup(content);
        }
    }

    private static String renderExecuteShellCommandTool(String content) {
        try {
            JSONObject arguments = parseToolArguments(content);
            String command = arguments.getString("command");

            StringBuilder builder = new StringBuilder();
            builder.append("[yellow]Tool:[/] [bold]execute_shell_command[/]");
            appendShellCommandCard(builder, command);
            return builder.toString();
        } catch (Exception ignored) {
            return "[yellow]Tool:[/] " + escapeMarkup(content);
        }
    }

    private static String renderExecuteTool(String content) {
        try {
            JSONObject arguments = parseToolArguments(content);
            String command = arguments.getString("command");

            StringBuilder builder = new StringBuilder();
            builder.append("[yellow]Tool:[/] [bold]execute[/]");
            appendShellCommandCard(builder, command);
            return builder.toString();
        } catch (Exception ignored) {
            return "[yellow]Tool:[/] " + escapeMarkup(content);
        }
    }

    private static void appendTodoCard(StringBuilder builder, int index, JSONObject todo) {
        String content = firstNonBlank(todo.getString("content"), "(empty todo)");
        String priority = firstNonBlank(todo.getString("priority"), "normal");
        String status = firstNonBlank(todo.getString("status"), "pending");
        String statusLabel = normalizeStatusLabel(status);
        List<String> wrappedContent = wrapText(content, TODO_CARD_WIDTH - 12);

        builder.append("\n  [dim]").append(index).append(".[/] ")
                .append(statusMarkup(statusLabel))
                .append(" ")
                .append(priorityMarkup(priority));
        for (String line : wrappedContent) {
            builder.append("\n     [white]").append(escapeMarkup(line)).append("[/]");
        }
    }

    private static void appendShellCommandCard(StringBuilder builder, String command) {
        String background = BLUE_BG;
        List<String> wrappedCommand = wrapText(firstNonBlank(command, "(empty command)"), TODO_CARD_WIDTH - 6);
        builder.append('\n').append(renderTodoCardLine("  ", background));
        for (String line : wrappedCommand) {
            builder.append('\n').append(renderTodoCardLine("    " + line, background));
        }
        builder.append('\n').append(renderTodoCardLine("  ", background));
    }

    private static String renderTodoCardLine(String text, String background) {
        return "[white on " + background + "]"
                + escapeMarkup(padRight("  " + nullSafeText(text) + "  ", TODO_CARD_WIDTH))
                + "[/]";
    }

    private static String priorityMarkup(String priority) {
        String normalized = priority == null ? "" : priority.toLowerCase();
        return switch (normalized) {
            case "high", "p0", "critical" -> "[white][HIGH][/] " + colorSquare("#f1c40f");
            case "medium", "med", "p1" -> "[white][MEDIUM][/] " + colorSquare("#5dade2");
            case "low", "p2" -> "[white][LOW][/] " + colorSquare("#95a5a6");
            default -> "[white][" + escapeMarkup(normalized.isBlank() ? "NORMAL" : normalized.toUpperCase()) + "][/] " + colorSquare("#bdc3c7");
        };
    }

    private static String statusMarkup(String statusLabel) {
        String normalized = statusLabel == null ? "" : statusLabel.toLowerCase();
        return switch (normalized) {
            case "completed", "done" -> "[white]" + escapeMarkup(statusLabel) + "[/] " + colorSquare(GREEN_BG);
            case "in progress", "in_progress", "active" -> "[white]" + escapeMarkup(statusLabel) + "[/] " + colorSquare(BLUE_BG);
            case "cancelled", "canceled", "blocked" -> "[white]" + escapeMarkup(statusLabel) + "[/] " + colorSquare(RED_BG);
            case "pending", "todo" -> "[white]" + escapeMarkup(statusLabel) + "[/] " + colorSquare(YELLOW_BG);
            default -> "[white]" + escapeMarkup(statusLabel) + "[/] " + colorSquare(GRAY_BG);
        };
    }

    private static String colorSquare(String colorHex) {
        return "[" + colorHex + "]•[/]";
    }

    private static String normalizeStatusLabel(String status) {
        String raw = status == null || status.isBlank() ? "pending" : status;
        return raw.replace('_', ' ').replace('-', ' ');
    }

    private static List<String> splitLines(String content) {
        if (content == null || content.isEmpty()) {
            return List.of();
        }
        String[] rawLines = content.split("\\R", -1);
        List<String> lines = new ArrayList<>(List.of(rawLines));
        if ((content.endsWith("\n") || content.endsWith("\r")) && !lines.isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        return lines;
    }

    private static String displayLineRange(Integer startLine, Integer endLine) {
        if (startLine == null && endLine == null) {
            return "?";
        }
        if (endLine == null || startLine != null && startLine.equals(endLine)) {
            return String.valueOf(startLine == null ? endLine : startLine);
        }
        return startLine + "-" + endLine;
    }

    private static String displayOperation(String operation) {
        if (operation == null || operation.isBlank()) {
            return "edit";
        }
        return operation.replace('_', ' ');
    }

    private static String nullSafe(String value) {
        return value == null || value.isBlank() ? "(unknown file)" : value;
    }

    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second;
    }

    private static JSONObject parseToolArguments(String content) {
        int jsonStart = content.indexOf('{');
        if (jsonStart < 0) {
            throw new IllegalArgumentException("tool arguments not found");
        }
        return JSON.parseObject(content.substring(jsonStart));
    }

    private static void appendLineEditDiff(
            StringBuilder builder,
            String operation,
            Integer startLine,
            Integer endLine,
            List<String> originalLines,
            List<String> replacementLines
    ) {
        int start = startLine == null ? 1 : startLine;
        int end = endLine == null ? start : endLine;
        String normalizedOperation = operation == null ? "" : operation.toLowerCase();
        switch (normalizedOperation) {
            case "replace" -> appendChangeSet(
                    builder,
                    sliceLines(
                            originalLines,
                            Math.max(1, start - EDIT_CONTEXT_LINES),
                            Math.min(originalLines.size(), end + EDIT_CONTEXT_LINES)
                    ),
                    Math.max(1, start - EDIT_CONTEXT_LINES),
                    replacementLines,
                    start
            );
            case "delete" -> appendChangeSet(
                    builder,
                    sliceLines(
                            originalLines,
                            Math.max(1, start - EDIT_CONTEXT_LINES),
                            Math.min(originalLines.size(), end + EDIT_CONTEXT_LINES)
                    ),
                    Math.max(1, start - EDIT_CONTEXT_LINES),
                    List.of(),
                    start
            );
            case "insert_before" -> appendChangeSet(
                    builder,
                    sliceLines(
                            originalLines,
                            Math.max(1, start - EDIT_CONTEXT_LINES),
                            Math.min(originalLines.size(), start + EDIT_CONTEXT_LINES)
                    ),
                    Math.max(1, start - EDIT_CONTEXT_LINES),
                    replacementLines,
                    start
            );
            case "insert_after" -> appendChangeSet(
                    builder,
                    sliceLines(
                            originalLines,
                            Math.max(1, end - EDIT_CONTEXT_LINES),
                            Math.min(originalLines.size(), end + EDIT_CONTEXT_LINES)
                    ),
                    Math.max(1, end - EDIT_CONTEXT_LINES),
                    replacementLines,
                    end + 1
            );
            default -> appendChangeSet(builder, List.of(), start, replacementLines, start);
        }
    }

    private static void appendEditToolHeader(
            StringBuilder builder,
            String verb,
            String filePath,
            int addedLines,
            int removedLines,
            String detail
    ) {
        builder.append("  [dim]●[/] [bold]")
                .append(verb)
                .append("[/] [white]")
                .append(escapeMarkup(nullSafe(filePath)))
                .append("[/] ")
                .append("[green](+")
                .append(addedLines)
                .append(")[/] ")
                .append("[red](-")
                .append(removedLines)
                .append(")[/]");
        if (detail != null && !detail.isBlank()) {
            builder.append(" [dim](")
                    .append(escapeMarkup(detail))
                    .append(")[/]");
        }
    }

    private static void appendChangeSet(
            StringBuilder builder,
            List<String> beforeLines,
            int beforeStartLine,
            List<String> afterLines,
            int afterStartLine
    ) {
        boolean hasBefore = beforeLines != null && !beforeLines.isEmpty();
        boolean hasAfter = afterLines != null && !afterLines.isEmpty();
        appendChangeLines(builder, beforeLines, beforeStartLine, "-");
        if (hasBefore && hasAfter) {
            builder.append('\n');
        }
        appendChangeLines(builder, afterLines, afterStartLine, "+");
        if (!hasBefore && !hasAfter) {
            builder.append("\n[dim](no visible content)[/]");
        }
    }

    private static void appendChangeLines(
            StringBuilder builder,
            List<String> lines,
            int startLine,
            String marker
    ) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        List<String> limitedLines = limitLines(lines, 60);
        for (int i = 0; i < limitedLines.size(); i++) {
            builder.append("\n")
                    .append(renderDiffLine(
                            startLine + i,
                            marker,
                            limitedLines.get(i),
                            "-".equals(marker) ? RED_BG : GREEN_BG
                    ));
        }
        if (lines.size() > limitedLines.size()) {
            builder.append("\n[dim]... ")
                    .append(lines.size() - limitedLines.size())
                    .append(" more ")
                    .append("-".equals(marker) ? "removed" : "added")
                    .append(" line(s)[/]");
        }
    }

    private static String renderDiffLine(int lineNumber, String marker, String text, String backgroundHex) {
        String content = "  " + marker + " " + lineNumber + " | " + nullSafeText(text);
        String padded = padRight(content, DIFF_LINE_WIDTH);
        return "[white on " + backgroundHex + "]" + escapeMarkup(padded) + "[/]";
    }

    private static List<String> sliceLines(List<String> lines, int startLine, int endLine) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }
        int from = Math.max(0, startLine - 1);
        int to = Math.min(lines.size(), Math.max(from, endLine));
        if (from >= to) {
            return List.of();
        }
        return new ArrayList<>(lines.subList(from, to));
    }

    private static List<String> limitLines(List<String> lines, int maxLines) {
        if (lines.size() <= maxLines) {
            return lines;
        }
        return new ArrayList<>(lines.subList(0, maxLines));
    }

    private static List<String> wrapText(String text, int maxWidth) {
        List<String> result = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            result.add("");
            return result;
        }
        for (String rawLine : splitLines(text)) {
            String remaining = rawLine;
            if (remaining.isEmpty()) {
                result.add("");
                continue;
            }
            while (remaining.length() > maxWidth) {
                int breakIndex = remaining.lastIndexOf(' ', maxWidth);
                if (breakIndex <= 0) {
                    breakIndex = maxWidth;
                }
                result.add(remaining.substring(0, breakIndex).trim());
                remaining = remaining.substring(breakIndex).trim();
            }
            if (!remaining.isEmpty()) {
                result.add(remaining);
            }
        }
        return result;
    }

    private static String padRight(String value, int width) {
        StringBuilder builder = new StringBuilder(value == null ? "" : value);
        while (builder.length() < width) {
            builder.append(' ');
        }
        return builder.toString();
    }

    private static List<String> readExistingLines(Path path) {
        try {
            if (path == null || !Files.exists(path) || !Files.isRegularFile(path)) {
                return List.of();
            }
            return splitLines(Files.readString(path));
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private static Path resolvePath(Path workspace, String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return null;
        }
        Path path = Path.of(filePath);
        if (path.isAbsolute() || workspace == null) {
            return path.normalize();
        }
        return workspace.resolve(filePath).normalize();
    }

    private static String nullSafeText(String value) {
        return value == null ? "" : value;
    }

    private static String restoreEscapedToolPayload(String content) {
        String prefix = "[yellow]Tool:[/] ";
        if (!content.startsWith(prefix + "\\[tool\\]")) {
            return null;
        }
        String escapedPayload = content.substring(prefix.length());
        return escapedPayload
                .replace("\\\\", "\\")
                .replace("\\[", "[")
                .replace("\\]", "]");
    }

    static String escapeMarkup(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("[", "\\[")
                .replace("]", "\\]");
    }
}
