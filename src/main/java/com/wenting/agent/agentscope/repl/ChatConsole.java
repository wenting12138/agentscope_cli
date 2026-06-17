package com.wenting.agent.agentscope.repl;

import com.wenting.agent.agentscope.stream.ChatOutput;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.reader.impl.completer.StringsCompleter;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import java.io.Closeable;
import java.io.IOException;
import java.util.Collection;

public final class ChatConsole implements Closeable {

    private final Terminal terminal;
    private final LineReader lineReader;
    private final ChatOutput chatOutput;

    private ChatConsole(Terminal terminal, LineReader lineReader, ChatOutput chatOutput) {
        this.terminal = terminal;
        this.lineReader = lineReader;
        this.chatOutput = chatOutput;
    }

    public static ChatConsole open(String prompt, Collection<String> commands) throws IOException {
        Terminal terminal = TerminalBuilder.builder()
                .system(true)
                .build();
        LineReader lineReader = LineReaderBuilder.builder()
                .terminal(terminal)
                .completer(new StringsCompleter(commands))
                .build();
        return new ChatConsole(terminal, lineReader, new JLineChatOutput(lineReader));
    }

    public ChatOutput chatOutput() {
        return chatOutput;
    }

    public String readLine(String prompt) {
        while (true) {
            try {
                return lineReader.readLine(prompt);
            } catch (UserInterruptException ex) {
                // Ignore Ctrl+C for the current input and continue reading.
            } catch (EndOfFileException ex) {
                return null;
            }
        }
    }

    @Override
    public void close() throws IOException {
        terminal.close();
    }
}
