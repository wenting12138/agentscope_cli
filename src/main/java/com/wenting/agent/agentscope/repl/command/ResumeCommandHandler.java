package com.wenting.agent.agentscope.repl.command;

import com.wenting.agent.agentscope.context.CliSessionSummary;
import java.util.List;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import com.wenting.agent.agentscope.repl.ReplContext;
import com.wenting.agent.agentscope.stream.TerminalOutput;

public final class ResumeCommandHandler implements ReplCommandHandler {

    private static final String COMMAND = "/resume";
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public boolean matches(String input) {
        return COMMAND.equalsIgnoreCase(input) || input.regionMatches(true, 0, COMMAND + " ", 0, COMMAND.length() + 1);
    }

    @Override
    public void handle(String input, ReplContext context) {
        List<CliSessionSummary> resumableSessions = context.sessionContext().resumableSessions();
        if (resumableSessions.isEmpty()) {
            TerminalOutput.println("No persisted resumable sessions found.");
            return;
        }

        if (COMMAND.equalsIgnoreCase(input)) {
            TerminalOutput.println("Resumable sessions:");
            for (int i = 0; i < resumableSessions.size(); i++) {
                CliSessionSummary session = resumableSessions.get(i);
                TerminalOutput.println((i + 1) + ". " + session.title()
                        + "  [" + formatTime(session.updatedAt()) + "]"
                        + "  [" + session.sessionId() + "]");
            }
            TerminalOutput.println("Use /resume <number|sessionId> to switch.");
            return;
        }

        String target = input.substring(COMMAND.length()).trim();
        if (target.isEmpty()) {
            TerminalOutput.println("Usage: /resume <number|sessionId>");
            return;
        }

        String resolvedSessionId = resolveSessionId(target, resumableSessions);
        if (resolvedSessionId == null) {
            TerminalOutput.println("Unknown resumable session: " + target);
            return;
        }

        if (!context.sessionContext().resumeSession(resolvedSessionId)) {
            TerminalOutput.println("Unable to resume session: " + resolvedSessionId);
            return;
        }
        TerminalOutput.println("Resumed session. sessionId=" + context.sessionContext().sessionId());
    }

    private String resolveSessionId(String target, List<CliSessionSummary> resumableSessions) {
        try {
            int index = Integer.parseInt(target);
            if (index >= 1 && index <= resumableSessions.size()) {
                return resumableSessions.get(index - 1).sessionId();
            }
        } catch (NumberFormatException ignored) {
            // Fall through to direct id match.
        }
        for (CliSessionSummary resumableSession : resumableSessions) {
            if (resumableSession.sessionId().equals(target)) {
                return resumableSession.sessionId();
            }
        }
        return null;
    }

    private String formatTime(String updatedAt) {
        if (updatedAt == null || updatedAt.isBlank()) {
            return "-";
        }
        try {
            return LocalDateTime.ofInstant(Instant.parse(updatedAt), ZoneId.systemDefault())
                    .format(TIME_FORMATTER);
        } catch (RuntimeException ignored) {
            return updatedAt;
        }
    }
}
