package com.wenting.agent.agentscope.ui.page;

import com.wenting.agent.agentscope.context.CliSessionSummary;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.toolkit.elements.MarkupTextAreaElement;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.MouseEvent;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Supplier;

public final class TambouiSessionsPage implements TambouiPageView {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Supplier<String> currentSessionIdSupplier;
    private final Supplier<List<CliSessionSummary>> resumableSessionsSupplier;
    private final MarkupTextAreaElement sessionsArea = new MarkupTextAreaElement();

    public TambouiSessionsPage(
            Supplier<String> currentSessionIdSupplier,
            Supplier<List<CliSessionSummary>> resumableSessionsSupplier
    ) {
        this.currentSessionIdSupplier = currentSessionIdSupplier;
        this.resumableSessionsSupplier = resumableSessionsSupplier;
    }

    @Override
    public TambouiPage pageId() {
        return TambouiPage.SESSIONS;
    }

    @Override
    public String title() {
        return "Sessions";
    }

    @Override
    public Element render() {
        return sessionsArea
                .markup(buildSessionsMarkup())
                .wrapWord()
                .fill();
    }

    @Override
    public EventResult handleKeyEvent(KeyEvent event) {
        return sessionsArea.handleKeyEvent(event, true);
    }

    @Override
    public EventResult handleMouseEvent(MouseEvent event) {
        return sessionsArea.handleMouseEvent(event);
    }

    private String buildSessionsMarkup() {
        StringBuilder builder = new StringBuilder();
        builder.append("[bold]Current session[/]\n");
        builder.append(currentSessionIdSupplier.get());
        builder.append("\n\n[bold]Resumable sessions[/]\n");
        List<CliSessionSummary> sessions = resumableSessionsSupplier.get();
        if (sessions.isEmpty()) {
            builder.append("[dim]No persisted resumable sessions.[/]");
        } else {
            for (int i = 0; i < sessions.size(); i++) {
                CliSessionSummary session = sessions.get(i);
                builder.append(i + 1)
                        .append(". [cyan]")
                        .append(TambouiMarkupSupport.escapeMarkup(session.title()))
                        .append("[/]\n   [dim]")
                        .append(TambouiMarkupSupport.escapeMarkup(formatSummaryMeta(session)))
                        .append("[/]\n");
            }
        }
        builder.append("\n[dim]Use /resume <number|sessionId> to restore, /clear to start a new conversation.[/]");
        return builder.toString();
    }

    private String formatSummaryMeta(CliSessionSummary session) {
        String formattedTime = formatTime(session.updatedAt());
        if (formattedTime.isBlank()) {
            return session.sessionId();
        }
        return formattedTime + "  " + session.sessionId();
    }

    private String formatTime(String updatedAt) {
        if (updatedAt == null || updatedAt.isBlank()) {
            return "";
        }
        try {
            return LocalDateTime.ofInstant(Instant.parse(updatedAt), ZoneId.systemDefault())
                    .format(TIME_FORMATTER);
        } catch (RuntimeException ignored) {
            return updatedAt;
        }
    }
}
