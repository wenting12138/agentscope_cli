/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package com.wenting.agent.agentscope.ui;

import dev.tamboui.layout.Position;
import dev.tamboui.layout.Size;
import dev.tamboui.terminal.AbstractBackend;
import dev.tamboui.terminal.Mode2027Status;
import dev.tamboui.terminal.Mode2027Support;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.Terminal.Signal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.InfoCmp;
import org.jline.utils.NonBlockingReader;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * JLine 3 based backend for terminal operations.
 */
public class JLineBackend extends AbstractBackend {

    private static final String ESC = "\033";
    private static final String CSI = ESC + "[";

    private final Terminal terminal;
    private final PrintWriter writer;
    private final NonBlockingReader reader;
    private final Deque<Integer> translatedInput = new ArrayDeque<>();
    private Attributes savedAttributes;
    private boolean inAlternateScreen;
    private boolean mouseEnabled;
    private boolean mode2027Enabled;

    public JLineBackend() throws IOException {
        this.terminal = TerminalBuilder.builder()
                .system(true)
                .jansi(true)
                .jna(true)
                .build();
        this.writer = terminal.writer();
        this.reader = terminal.reader();
        this.inAlternateScreen = false;
        this.mouseEnabled = false;
        this.mode2027Enabled = false;
    }

    @Override
    public void flush() throws IOException {
        writer.flush();
    }

    @Override
    public void clear() throws IOException {
        writer.print(CSI + "2J");
        writer.print(CSI + "H");
        writer.flush();
    }

    @Override
    public Size size() throws IOException {
        return new Size(terminal.getWidth(), terminal.getHeight());
    }

    @Override
    public void showCursor() throws IOException {
        writer.print(CSI + "?25h");
        writer.flush();
    }

    @Override
    public void hideCursor() throws IOException {
        writer.print(CSI + "?25l");
        writer.flush();
    }

    @Override
    public Position getCursorPosition() throws IOException {
        return Position.ORIGIN;
    }

    @Override
    public void enterAlternateScreen() throws IOException {
        terminal.puts(InfoCmp.Capability.enter_ca_mode);
        writer.flush();
        inAlternateScreen = true;
    }

    @Override
    public void leaveAlternateScreen() throws IOException {
        terminal.puts(InfoCmp.Capability.exit_ca_mode);
        writer.flush();
        inAlternateScreen = false;
    }

    @Override
    public void enableRawMode() throws IOException {
        savedAttributes = terminal.getAttributes();
        terminal.enterRawMode();
        Attributes attrs = terminal.getAttributes();
        attrs.setLocalFlag(Attributes.LocalFlag.ISIG, false);
        terminal.setAttributes(attrs);

        Mode2027Status status = Mode2027Support.query(this, 500);
        if (status.isSupported()) {
            Mode2027Support.enable(this);
            mode2027Enabled = true;
        }
    }

    @Override
    public void disableRawMode() throws IOException {
        if (mode2027Enabled) {
            Mode2027Support.disable(this);
            mode2027Enabled = false;
        }
        if (savedAttributes != null) {
            terminal.setAttributes(savedAttributes);
        }
    }

    @Override
    public void enableMouseCapture() throws IOException {
        mouseEnabled = terminal.trackMouse(Terminal.MouseTracking.Normal);
        if (!mouseEnabled) {
            writer.print(CSI + "?1000h");
            writer.print(CSI + "?1002h");
            writer.print(CSI + "?1003h");
            writer.print(CSI + "?1015h");
            writer.print(CSI + "?1006h");
            writer.flush();
            mouseEnabled = true;
        }
    }

    @Override
    public void disableMouseCapture() throws IOException {
        if (mouseEnabled) {
            terminal.trackMouse(Terminal.MouseTracking.Off);
            writer.print(CSI + "?1006l");
            writer.print(CSI + "?1015l");
            writer.print(CSI + "?1003l");
            writer.print(CSI + "?1002l");
            writer.print(CSI + "?1000l");
            writer.flush();
            mouseEnabled = false;
        }
    }

    @Override
    public void enableBracketedPaste() throws IOException {
        writer.print(CSI + "?2004h");
        writer.flush();
    }

    @Override
    public void disableBracketedPaste() throws IOException {
        writer.print(CSI + "?2004l");
        writer.flush();
    }

    @Override
    public void scrollUp(int lines) throws IOException {
        writer.print(CSI + lines + "S");
        writer.flush();
    }

    @Override
    public void scrollDown(int lines) throws IOException {
        writer.print(CSI + lines + "T");
        writer.flush();
    }

    @Override
    public void insertLines(int n) throws IOException {
        if (n > 0) {
            writer.print(CSI + n + "L");
        }
    }

    @Override
    public void deleteLines(int n) throws IOException {
        if (n > 0) {
            writer.print(CSI + n + "M");
        }
    }

    @Override
    public void moveCursorUp(int n) throws IOException {
        if (n > 0) {
            writer.print(CSI + n + "A");
        }
    }

    @Override
    public void moveCursorDown(int n) throws IOException {
        if (n > 0) {
            writer.print(CSI + n + "B");
        }
    }

    @Override
    public void moveCursorRight(int n) throws IOException {
        if (n > 0) {
            writer.print(CSI + n + "C");
        }
    }

    @Override
    public void moveCursorLeft(int n) throws IOException {
        if (n > 0) {
            writer.print(CSI + n + "D");
        }
    }

    @Override
    public void eraseToEndOfLine() throws IOException {
        writer.print(CSI + "K");
    }

    @Override
    public void carriageReturn() throws IOException {
        writer.print("\r");
    }

    @Override
    public void writeRaw(byte[] data) throws IOException {
        terminal.output().write(data);
    }

    @Override
    public void writeRaw(String data) {
        writer.print(data);
    }

    @Override
    public void onResize(Runnable handler) {
        terminal.handle(Signal.WINCH, signal -> handler.run());
    }

    private int peekedCodePoint = -2;

    @Override
    public int read(int timeoutMs) throws IOException {
        if (!translatedInput.isEmpty()) {
            return translatedInput.removeFirst();
        }
        if (peekedCodePoint != -2) {
            int value = peekedCodePoint;
            peekedCodePoint = -2;
            return value;
        }
        return readCodePoint(timeoutMs);
    }

    @Override
    public int peek(int timeoutMs) throws IOException {
        if (!translatedInput.isEmpty()) {
            return translatedInput.peekFirst();
        }
        if (peekedCodePoint == -2) {
            peekedCodePoint = readCodePoint(timeoutMs);
        }
        return peekedCodePoint;
    }

    private int readCodePoint(int timeoutMs) throws IOException {
        int codePoint = reader.read(timeoutMs);
        if (codePoint == 27) {
            int translated = maybeTranslateX10Mouse(timeoutMs);
            if (translated != Integer.MIN_VALUE) {
                return translated;
            }
        }
        if (codePoint < 0 || !Character.isHighSurrogate((char) codePoint)) {
            return codePoint;
        }
        int low = reader.read(50);
        if (low >= 0 && Character.isLowSurrogate((char) low)) {
            return Character.toCodePoint((char) codePoint, (char) low);
        }
        return codePoint;
    }

    private int maybeTranslateX10Mouse(int timeoutMs) throws IOException {
        int openBracket = reader.read(5);
        if (openBracket != '[') {
            if (openBracket >= 0) {
                translatedInput.addLast(openBracket);
            }
            return Integer.MIN_VALUE;
        }

        int marker = reader.read(5);
        if (marker != 'M') {
            translatedInput.addLast((int) '[');
            if (marker >= 0) {
                translatedInput.addLast(marker);
            }
            return Integer.MIN_VALUE;
        }

        int buttonChar = reader.read(timeoutMs);
        int columnChar = reader.read(timeoutMs);
        int rowChar = reader.read(timeoutMs);
        if (buttonChar < 0 || columnChar < 0 || rowChar < 0) {
            translatedInput.addLast((int) '[');
            translatedInput.addLast((int) 'M');
            if (buttonChar >= 0) {
                translatedInput.addLast(buttonChar);
            }
            if (columnChar >= 0) {
                translatedInput.addLast(columnChar);
            }
            if (rowChar >= 0) {
                translatedInput.addLast(rowChar);
            }
            return Integer.MIN_VALUE;
        }

        int buttonCode = buttonChar - ' ';
        int column = columnChar - ' ';
        int row = rowChar - ' ';
        String sgr = "\033[<" + buttonCode + ";" + column + ";" + row + "M";
        for (int i = 1; i < sgr.length(); i++) {
            translatedInput.addLast((int) sgr.charAt(i));
        }
        return sgr.charAt(0);
    }

    @Override
    public void close() throws IOException {
        writer.print(CSI + "0m");
        if (mouseEnabled) {
            disableMouseCapture();
        }
        if (inAlternateScreen) {
            leaveAlternateScreen();
        }
        showCursor();
        disableRawMode();
        writer.flush();
        terminal.close();
    }

    public Terminal jlineTerminal() {
        return terminal;
    }
}
