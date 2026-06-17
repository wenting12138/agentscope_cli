package com.wenting.agent.agentscope.ui.page;

import com.wenting.agent.agentscope.context.CliSessionSummary;
import dev.tamboui.layout.Constraint;
import dev.tamboui.style.Color;
import dev.tamboui.style.Style;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.element.StyledElement;
import dev.tamboui.toolkit.elements.ListElement;
import dev.tamboui.toolkit.elements.MarkupTextAreaElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.MouseEvent;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.text;

public final class TambouiResumePage implements TambouiPageView {

    private static final Color DIM = Color.rgb(127, 140, 141);
    private static final Color BRIGHT = Color.rgb(236, 240, 241);
    private static final Color CYAN = Color.rgb(52, 152, 219);
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Supplier<List<CliSessionSummary>> resumableSessionsSupplier;
    private final Consumer<String> resumeAction;
    private final ListElement<CliSessionSummary> sessionList = new ListElement<>();

    public TambouiResumePage(
            Supplier<List<CliSessionSummary>> resumableSessionsSupplier,
            Consumer<String> resumeAction
    ) {
        this.resumableSessionsSupplier = resumableSessionsSupplier;
        this.resumeAction = resumeAction;
    }

    @Override
    public TambouiPage pageId() {
        return TambouiPage.RESUME;
    }

    @Override
    public String title() {
        return "Resume Session";
    }

    @Override
    public Element render() {
        List<CliSessionSummary> sessions = resumableSessionsSupplier.get();
        if (sessions.isEmpty()) {
            return column(
                    text("No resumable sessions found.").fg(BRIGHT),
                    text("Use /clear or /new to create another session first.").fg(DIM)
            ).fill();
        }

        return sessionList
                .data(sessions, this::renderSessionItem)
                .highlightSymbol("> ")
                .highlightStyle(Style.EMPTY.fg(CYAN).bold())
                .selected(Math.min(sessionList.selected(), sessions.size() - 1))
                .fill();
    }

    @Override
    public EventResult handleKeyEvent(KeyEvent event) {
        if (event.isKey(KeyCode.ENTER)) {
            return resumeSelectedSession();
        }
        return sessionList.handleKeyEvent(event, true);
    }

    @Override
    public EventResult handleMouseEvent(MouseEvent event) {
        return sessionList.handleMouseEvent(event);
    }

    @Override
    public void onPageActivated() {
        List<CliSessionSummary> sessions = resumableSessionsSupplier.get();
        if (!sessions.isEmpty()) {
            sessionList.selected(Math.min(sessionList.selected(), sessions.size() - 1));
        }
    }

    @Override
    public boolean submit() {
        return resumeSelectedSession().isHandled();
    }

    private EventResult resumeSelectedSession() {
        List<CliSessionSummary> sessions = resumableSessionsSupplier.get();
        if (sessions.isEmpty()) {
            return EventResult.HANDLED;
        }
        int index = Math.min(sessionList.selected(), sessions.size() - 1);
        resumeAction.accept(sessions.get(index).sessionId());
        return EventResult.HANDLED;
    }

    private StyledElement<?> renderSessionItem(CliSessionSummary session) {
        return new MarkupTextAreaElement()
                .markup("[bold]" + TambouiMarkupSupport.escapeMarkup(session.title()) + "[/]\n"
                        + "[dim]" + TambouiMarkupSupport.escapeMarkup(formatSummaryMeta(session)) + "[/]")
                .constraint(Constraint.length(2));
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
