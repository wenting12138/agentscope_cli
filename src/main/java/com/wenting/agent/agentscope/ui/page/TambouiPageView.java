package com.wenting.agent.agentscope.ui.page;

import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.MouseEvent;

public interface TambouiPageView {

    TambouiPage pageId();

    String title();

    Element render();

    EventResult handleKeyEvent(KeyEvent event);

    EventResult handleMouseEvent(MouseEvent event);

    default void onPageActivated() {
    }

    default void scrollToBottom() {
    }

    default boolean submit() {
        return false;
    }
}
