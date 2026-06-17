package com.wenting.agent.agentscope.repl;

import com.wenting.agent.agentscope.context.CliChatMessage;

import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.List;

public final class ConversationClipboard {

    private ConversationClipboard() {
    }

    public static boolean copyTranscript(List<CliChatMessage> messages) {
        return copyText(formatTranscript(messages));
    }

    public static String formatTranscript(List<CliChatMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (CliChatMessage message : messages) {
            if (message == null) {
                continue;
            }
            String formatted = formatMessage(message);
            if (formatted == null || formatted.isBlank()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append("\n\n");
            }
            builder.append(formatted.trim());
        }
        return builder.toString();
    }

    private static String formatMessage(CliChatMessage message) {
        return switch (message.kind()) {
            case USER -> "You:\n" + nullSafe(message.content());
            case ASSISTANT -> nullSafe(message.content());
            case TOOL -> "Tool:\n" + stripMarkup(nullSafe(message.content()));
            case ERROR -> "Error:\n" + stripMarkup(nullSafe(message.content()));
            case META -> stripMarkup(nullSafe(message.content()));
            case SYSTEM -> stripMarkup(nullSafe(message.content()));
        };
    }

    private static boolean copyText(String text) {
        if (GraphicsEnvironment.isHeadless()) {
            return false;
        }
        try {
            Toolkit.getDefaultToolkit()
                    .getSystemClipboard()
                    .setContents(new StringSelection(text == null ? "" : text), null);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String stripMarkup(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value
                .replaceAll("\\[(?:/|[a-zA-Z]+(?: [^\\]]+)?)\\]", "")
                .replaceAll("\n{3,}", "\n\n")
                .trim();
    }

    private static String nullSafe(String value) {
        return value == null ? "" : value;
    }
}
