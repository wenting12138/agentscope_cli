package com.wenting.agent.agentscope.ui.page;

import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.toolkit.elements.MarkupTextAreaElement;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.MouseEvent;

public final class TambouiHelpPage implements TambouiPageView {

    private final MarkupTextAreaElement helpArea = new MarkupTextAreaElement();

    @Override
    public TambouiPage pageId() {
        return TambouiPage.HELP;
    }

    @Override
    public String title() {
        return "Help";
    }

    @Override
    public Element render() {
        return helpArea
                .markup("""
                        [bold]Navigation[/]
                        [cyan]/chat[/]              Open conversation page
                        [cyan]/resume[/]            Open resumable-session picker
                        [cyan]/sessions[/]          Open session overview page
                        [cyan]/help[/]              Open help page
                        
                        [bold]Conversation[/]
                        [cyan]/init[/]              Start repository guidance setup flow
                        [cyan]/copy[/]             Copy current conversation to clipboard
                        [cyan]/config[/]           Show current model and workspace config
                        [cyan]/new[/]               Start a fresh conversation
                        [cyan]/clear[/]             Start a fresh conversation and keep old ones resumable
                        [cyan]/resume <n|id>[/]     Restore a saved session
                        [cyan]/session[/]           Show current session id
                        [cyan]/session <id>[/]      Switch to a session id
                        
                        [bold]Agent[/]
                        [cyan]/subagent[/]          Show active subagents
                        [cyan]/verbose on|off[/]    Toggle verbose stream output
                        [cyan]/exit[/]              Exit CLI
                        
                        [dim]Use PgUp/PgDn/Home/End or mouse wheel to scroll the current page.[/]
                        """)
                .wrapWord()
                .fill();
    }

    @Override
    public EventResult handleKeyEvent(KeyEvent event) {
        return helpArea.handleKeyEvent(event, true);
    }

    @Override
    public EventResult handleMouseEvent(MouseEvent event) {
        return helpArea.handleMouseEvent(event);
    }
}
