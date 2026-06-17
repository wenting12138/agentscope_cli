package com.wenting.agent.agentscope.ui.page;

import com.wenting.agent.agentscope.context.CliChatMessage;
import dev.tamboui.layout.Constraint;
import dev.tamboui.style.Color;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.ListElement;
import dev.tamboui.toolkit.elements.TextElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.toolkit.elements.MarkupTextAreaElement;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.MouseEvent;
import dev.tamboui.tui.event.MouseEventKind;
import dev.tamboui.widgets.common.ScrollBarPolicy;
import dev.tamboui.widgets.spinner.SpinnerState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.spinner;
import static dev.tamboui.toolkit.Toolkit.text;

public final class TambouiChatPage implements TambouiPageView {

    private static final Color YELLOW = Color.rgb(241, 196, 15);
    private static final int TRANSCRIPT_BOTTOM_PADDING_LINES = 8;

    private final Supplier<String> titleSupplier;
    private final Supplier<List<CliChatMessage>> messagesSupplier;
    private final BooleanSupplier processingSupplier;
    private final SpinnerState spinnerState;
    private final MarkupTextAreaElement transcriptArea = new MarkupTextAreaElement();
    private boolean pendingScrollToBottom = true;
    private boolean autoFollowBottom = true;
    private int forceScrollTicks;

    public TambouiChatPage(
            Supplier<String> titleSupplier,
            Supplier<List<CliChatMessage>> messagesSupplier,
            BooleanSupplier processingSupplier,
            SpinnerState spinnerState
    ) {
        this.titleSupplier = titleSupplier;
        this.messagesSupplier = messagesSupplier;
        this.processingSupplier = processingSupplier;
        this.spinnerState = spinnerState;
    }

    @Override
    public TambouiPage pageId() {
        return TambouiPage.CHAT;
    }

    @Override
    public String title() {
        return "Conversation  " + titleSupplier.get();
    }

    @Override
    public Element render() {
        List<Element> body = new ArrayList<>();
        body.add(
                transcriptArea
                        .markup(buildMarkupTranscript())
                        .wrapWord()
                        .scrollbar(ScrollBarPolicy.AS_NEEDED)
                        .fill()
        );
        if (pendingScrollToBottom || forceScrollTicks > 0 || (processingSupplier.getAsBoolean() && autoFollowBottom)) {
            transcriptArea.state().scrollToBottom();
            pendingScrollToBottom = false;
            if (forceScrollTicks > 0) {
                forceScrollTicks--;
            }
        }
        if (processingSupplier.getAsBoolean()) {
            body.add(
                    row(
                            spinner().state(spinnerState).fg(YELLOW),
                            text(" thinking...").fg(YELLOW)
                    ).constraint(Constraint.length(1))
            );
        }
        return column(body.toArray(new Element[0])).fill();
    }

    @Override
    public EventResult handleKeyEvent(KeyEvent event) {
        if (event != null) {
            if (event.isKey(KeyCode.UP) || event.isKey(KeyCode.PAGE_UP) || event.isKey(KeyCode.HOME)) {
                autoFollowBottom = false;
            } else if (event.isKey(KeyCode.END)) {
                autoFollowBottom = true;
                pendingScrollToBottom = true;
            }
        }
        return transcriptArea.handleKeyEvent(event, true);
    }

    @Override
    public EventResult handleMouseEvent(MouseEvent event) {
        if (event != null) {
            if (event.kind() == MouseEventKind.SCROLL_UP) {
                autoFollowBottom = false;
            } else if (event.kind() == MouseEventKind.SCROLL_DOWN) {
                autoFollowBottom = true;
            }
        }
        return transcriptArea.handleMouseEvent(event);
    }

    @Override
    public void scrollToBottom() {
        pendingScrollToBottom = true;
        autoFollowBottom = true;
    }

    public void forceScrollToBottom() {
        pendingScrollToBottom = true;
        autoFollowBottom = true;
        forceScrollTicks = 3;
    }

    @Override
    public void onPageActivated() {
        pendingScrollToBottom = true;
        autoFollowBottom = true;
    }

    private String buildMarkupTranscript() {
        StringBuilder builder = new StringBuilder();
        int pastedTextIndex = 0;
        for (CliChatMessage message : messagesSupplier.get()) {
            if (builder.length() > 0) {
                builder.append("\n\n");
            }
            int currentPastedTextIndex = 0;
            if (message.kind() == CliChatMessage.MessageKind.USER
                    && TambouiMarkupSupport.isLargePastedText(message.content())) {
                pastedTextIndex++;
                currentPastedTextIndex = pastedTextIndex;
            }
            builder.append(TambouiMarkupSupport.renderChatMessage(message, currentPastedTextIndex));
        }
        for (int i = 0; i < TRANSCRIPT_BOTTOM_PADDING_LINES; i++) {
            builder.append('\n');
        }
        return builder.toString();
    }
}
