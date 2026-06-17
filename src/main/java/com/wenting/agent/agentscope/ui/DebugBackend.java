package com.wenting.agent.agentscope.ui;

import dev.tamboui.buffer.DiffResult;
import dev.tamboui.layout.Position;
import dev.tamboui.layout.Size;
import dev.tamboui.terminal.Backend;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

final class DebugBackend implements Backend {

    private final Backend delegate;
    private final BufferedWriter writer;

    DebugBackend(Backend delegate, Path logFile) throws IOException {
        this.delegate = delegate;
        Files.createDirectories(logFile.getParent());
        this.writer = Files.newBufferedWriter(
                logFile,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );
        log("debug-backend-start backend=" + delegate.getClass().getName());
    }

    @Override
    public void draw(DiffResult diff) throws IOException {
        delegate.draw(diff);
    }

    @Override
    public void flush() throws IOException {
        delegate.flush();
    }

    @Override
    public void clear() throws IOException {
        delegate.clear();
    }

    @Override
    public Size size() throws IOException {
        return delegate.size();
    }

    @Override
    public void showCursor() throws IOException {
        delegate.showCursor();
    }

    @Override
    public void hideCursor() throws IOException {
        delegate.hideCursor();
    }

    @Override
    public Position getCursorPosition() throws IOException {
        return delegate.getCursorPosition();
    }

    @Override
    public void setCursorPosition(Position position) throws IOException {
        delegate.setCursorPosition(position);
    }

    @Override
    public void enterAlternateScreen() throws IOException {
        delegate.enterAlternateScreen();
    }

    @Override
    public void leaveAlternateScreen() throws IOException {
        delegate.leaveAlternateScreen();
    }

    @Override
    public void enableRawMode() throws IOException {
        delegate.enableRawMode();
    }

    @Override
    public void disableRawMode() throws IOException {
        delegate.disableRawMode();
    }

    @Override
    public void enableMouseCapture() throws IOException {
        log("enable-mouse-capture");
        delegate.enableMouseCapture();
    }

    @Override
    public void disableMouseCapture() throws IOException {
        log("disable-mouse-capture");
        delegate.disableMouseCapture();
    }

    @Override
    public void enableBracketedPaste() throws IOException {
        delegate.enableBracketedPaste();
    }

    @Override
    public void disableBracketedPaste() throws IOException {
        delegate.disableBracketedPaste();
    }

    @Override
    public void scrollUp(int lines) throws IOException {
        delegate.scrollUp(lines);
    }

    @Override
    public void scrollDown(int lines) throws IOException {
        delegate.scrollDown(lines);
    }

    @Override
    public void writeRaw(byte[] data) throws IOException {
        delegate.writeRaw(data);
    }

    @Override
    public void writeRaw(String data) throws IOException {
        delegate.writeRaw(data);
    }

    @Override
    public void writeRaw(CharSequence data) throws IOException {
        delegate.writeRaw(data);
    }

    @Override
    public void onResize(Runnable handler) {
        delegate.onResize(handler);
    }

    @Override
    public int read(int timeoutMs) throws IOException {
        int value = delegate.read(timeoutMs);
        if (value != -2) {
            log("read timeoutMs=" + timeoutMs + " value=" + formatValue(value));
        }
        return value;
    }

    @Override
    public int peek(int timeoutMs) throws IOException {
        int value = delegate.peek(timeoutMs);
        if (value != -2) {
            log("peek timeoutMs=" + timeoutMs + " value=" + formatValue(value));
        }
        return value;
    }

    @Override
    public void insertLines(int n) throws IOException {
        delegate.insertLines(n);
    }

    @Override
    public void deleteLines(int n) throws IOException {
        delegate.deleteLines(n);
    }

    @Override
    public void moveCursorUp(int n) throws IOException {
        delegate.moveCursorUp(n);
    }

    @Override
    public void moveCursorDown(int n) throws IOException {
        delegate.moveCursorDown(n);
    }

    @Override
    public void moveCursorRight(int n) throws IOException {
        delegate.moveCursorRight(n);
    }

    @Override
    public void moveCursorLeft(int n) throws IOException {
        delegate.moveCursorLeft(n);
    }

    @Override
    public void eraseToEndOfLine() throws IOException {
        delegate.eraseToEndOfLine();
    }

    @Override
    public void carriageReturn() throws IOException {
        delegate.carriageReturn();
    }

    @Override
    public void close() throws IOException {
        IOException thrown = null;
        try {
            log("debug-backend-close");
        } catch (IOException ex) {
            thrown = ex;
        }
        try {
            writer.close();
        } catch (IOException ex) {
            if (thrown == null) {
                thrown = ex;
            }
        }
        try {
            delegate.close();
        } catch (IOException ex) {
            if (thrown == null) {
                thrown = ex;
            }
        }
        if (thrown != null) {
            throw thrown;
        }
    }

    private synchronized void log(String message) throws IOException {
        String line = Instant.now() + " " + message;
//        System.err.println(line);
        writer.write(line);
        writer.newLine();
        writer.flush();
    }

    private String formatValue(int value) {
        if (value == -1) {
            return "EOF";
        }
        if (value == 27) {
            return "ESC(27)";
        }
        if (value >= 32 && value <= 126) {
            return "'" + (char) value + "'(" + value + ")";
        }
        if (Character.isValidCodePoint(value)) {
            return "U+" + String.format("%04X", value) + "(" + value + ")";
        }
        return Integer.toString(value);
    }
}
