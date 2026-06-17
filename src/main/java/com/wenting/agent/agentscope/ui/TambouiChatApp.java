package com.wenting.agent.agentscope.ui;

import com.wenting.agent.agentscope.ChatStreamer;
import com.wenting.agent.agentscope.context.CliChatMessage;
import com.wenting.agent.agentscope.context.CliRuntimeContext;
import com.wenting.agent.agentscope.repl.ReplContext;
import com.wenting.agent.agentscope.repl.ChatInputController;
import com.wenting.agent.agentscope.repl.command.ClearCommandHandler;
import com.wenting.agent.agentscope.repl.command.CopyCommandHandler;
import com.wenting.agent.agentscope.repl.command.ConfigCommandHandler;
import com.wenting.agent.agentscope.repl.command.ExitCommandHandler;
import com.wenting.agent.agentscope.repl.command.InitCommandHandler;
import com.wenting.agent.agentscope.repl.command.NewSessionCommandHandler;
import com.wenting.agent.agentscope.repl.command.ReplCommandHandler;
import com.wenting.agent.agentscope.repl.command.ResumeCommandHandler;
import com.wenting.agent.agentscope.repl.command.SessionCommandHandler;
import com.wenting.agent.agentscope.repl.command.SubagentCommandHandler;
import com.wenting.agent.agentscope.repl.command.VerboseCommandHandler;
import com.wenting.agent.agentscope.stream.TerminalOutput;
import com.wenting.agent.agentscope.prompt.InitCommandPrompt;
import com.wenting.agent.agentscope.ui.page.TambouiChatPage;
import com.wenting.agent.agentscope.ui.page.TambouiHelpPage;
import com.wenting.agent.agentscope.ui.page.TambouiMarkupSupport;
import com.wenting.agent.agentscope.ui.page.TambouiPage;
import com.wenting.agent.agentscope.ui.page.TambouiPageView;
import com.wenting.agent.agentscope.ui.page.TambouiResumePage;
import com.wenting.agent.agentscope.ui.page.TambouiSessionsPage;
import dev.tamboui.layout.Constraint;
import dev.tamboui.style.Color;
import dev.tamboui.terminal.Backend;
import dev.tamboui.toolkit.app.ToolkitRunner;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.TextInputElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.TuiConfig;
import dev.tamboui.tui.bindings.Actions;
import dev.tamboui.tui.bindings.BindingSets;
import dev.tamboui.tui.bindings.Bindings;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.tui.event.MouseEvent;
import dev.tamboui.tui.event.MouseEventKind;
import dev.tamboui.tui.event.PasteEvent;
import dev.tamboui.widgets.input.TextInputState;
import dev.tamboui.widgets.spinner.SpinnerState;
import io.agentscope.core.message.UserMessage;
import io.agentscope.harness.agent.HarnessAgent;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.spacer;
import static dev.tamboui.toolkit.Toolkit.text;

public final class TambouiChatApp {

    private static final Color DIM = Color.rgb(127, 140, 141);
    private static final Color BRIGHT = Color.rgb(236, 240, 241);
    private static final Color GREEN = Color.rgb(46, 204, 113);
    private static final Color YELLOW = Color.rgb(241, 196, 15);
    private static final int MAX_COMMAND_SUGGESTIONS = 6;
    private static final int PASTE_SUMMARY_THRESHOLD = 20;
    private static final Duration TICK_RATE = Duration.ofMillis(80);

    private final HarnessAgent agent;
    private final CliRuntimeContext runtimeContext;
    private final ReplContext replContext;
    private final List<ReplCommandHandler> commandHandlers;
    private final List<String> commandSuggestions;
    private final List<CliChatMessage> messages = new ArrayList<>();
    private final TextInputState inputState = new TextInputState();
    private final Map<String, String> pastedInputTexts = new LinkedHashMap<>();
    private final SpinnerState spinnerState = new SpinnerState();
    private final Map<TambouiPage, TambouiPageView> pages;
    private final ExecutorService agentExecutor = Executors.newSingleThreadExecutor();
    private ToolkitRunner runner;
    private boolean processing;
    private TambouiPage currentPage = TambouiPage.CHAT;
    private int commandSuggestionIndex;
    private int pastedInputCounter;

    public TambouiChatApp(HarnessAgent agent, CliRuntimeContext runtimeContext) {
        this.agent = agent;
        this.runtimeContext = runtimeContext;
        this.replContext = new ReplContext(agent, runtimeContext);
        this.commandHandlers = List.of(
                new ExitCommandHandler(),
                new ClearCommandHandler(),
                new CopyCommandHandler(),
                new ConfigCommandHandler(),
                new InitCommandHandler(),
                new NewSessionCommandHandler(),
                new ResumeCommandHandler(),
                new SessionCommandHandler(),
                new SubagentCommandHandler(),
                new VerboseCommandHandler()
        );
        this.commandSuggestions = createCommandSuggestions();
        this.pages = createPages();
    }

    public void run() throws Exception {
        Backend backend = new JLineBackend();
        TuiConfig config = TuiConfig.builder()
                .tickRate(TICK_RATE)
                .mouseCapture(true)
                .bracketedPaste(true)
                .backend(backend)
                .bindings(createBindings())
                .build();

        loadMessagesFromSession();
        bootstrapMessagesIfNeeded();

        try (ToolkitRunner toolkitRunner = ToolkitRunner.create(config)) {
            this.runner = toolkitRunner;
            TerminalOutput.bind(new TambouiChatOutput(toolkitRunner, this::appendOutputLine));
            toolkitRunner.eventRouter().addGlobalHandler(this::handleGlobalEvent);
            toolkitRunner.run(this::render);
        } finally {
            TerminalOutput.clear();
            agentExecutor.shutdownNow();
        }
    }

    private Element render() {
        spinnerState.advance();
        return column(
                renderHeader(),
                activePage().render(),
                column(
                        text(" ").constraint(Constraint.length(1)),
                        text("----------------------------------------------------------------------------------------------------").fg(DIM).constraint(Constraint.length(1)),
                        text(" ").constraint(Constraint.length(1))
                ).length(2),
                renderComposerPanel()
        ).id("agentscope-chat");
    }

    private Element renderHeader() {
        return row(
                text(activePage().title()).fg(BRIGHT).bold(),
                spacer(),
                text("/chat /resume /sessions /help").fg(DIM)
        ).constraint(Constraint.length(1));
    }

    private Element renderStatusLine() {
        return row(
                text("model ").fg(DIM),
                text(runtimeContext.configurationContext().modelId()).fg(BRIGHT),
                text("  workspace ").fg(DIM),
                text(runtimeContext.configurationContext().userWorkspace().toAbsolutePath().toString()).fg(BRIGHT)
        ).constraint(Constraint.length(1));
    }

    private Element renderComposerPanel() {
        List<Element> composerElements = new ArrayList<>();
        TextInputElement inputElement = new TextInputElement(inputState);
        inputElement.onSubmit(this::submitInput);
        inputElement.showCursor(!processing);
        inputElement.placeholder(processing ? "Waiting for response..." : "Ask anything or use /help");
        composerElements.add(
                row(
                        text(processing ? " ... " : " > ").fg(processing ? YELLOW : GREEN).bold()
                                .constraint(Constraint.length(6)),
                                inputElement
                                .constraint(Constraint.fill())
                ).constraint(Constraint.length(1))
        );

        Element suggestionLine = renderCommandSuggestionLine();
        if (suggestionLine != null) {
            composerElements.add(suggestionLine);
        }
        composerElements.add(renderStatusLine());

        return column(composerElements.toArray(new Element[0])).length(composerElements.size());
    }

    private Element renderCommandSuggestionLine() {
        List<String> matches = matchingCommands(inputState.text());
        if (matches.isEmpty()) {
            commandSuggestionIndex = 0;
            return null;
        }
        commandSuggestionIndex = Math.min(commandSuggestionIndex, matches.size() - 1);
        StringBuilder joined = new StringBuilder();
        for (int i = 0; i < matches.size(); i++) {
            if (i > 0) {
                joined.append("   ");
            }
            if (i == commandSuggestionIndex) {
                joined.append("[").append(matches.get(i)).append("]");
            } else {
                joined.append(matches.get(i));
            }
        }
        return row(
                text("cmd ").fg(DIM).constraint(Constraint.length(6)),
                text(joined.toString()).fg(YELLOW).constraint(Constraint.fill())
        ).constraint(Constraint.length(1));
    }

    private void submitInput() {
        if (processing) {
            return;
        }

        String rawInput = inputState.text();
        List<String> commandMatches = matchingCommands(rawInput);
        if (!commandMatches.isEmpty()) {
            commandSuggestionIndex = Math.min(commandSuggestionIndex, commandMatches.size() - 1);
            String selectedCommand = commandMatches.get(commandSuggestionIndex);
            if (!selectedCommand.equals(rawInput.stripLeading())) {
                inputState.setText(selectedCommand);
                inputState.moveCursorToEnd();
                return;
            }
        }

        String input = expandPastedInput(inputState.text()).trim();
        if (input.isEmpty()) {
            if (activePage().submit()) {
                inputState.clear();
                clearPastedInputCache();
            }
            return;
        }

        inputState.clear();
        clearPastedInputCache();

        if (handleLocalPageCommand(input)) {
            return;
        }

        if (InitCommandHandler.COMMAND.equalsIgnoreCase(input)) {
            startSpecialPromptTurn(InitCommandHandler.COMMAND, InitCommandPrompt.PROMPT);
            return;
        }

        String beforeSessionId = runtimeContext.sessionContext().sessionId();
        if (dispatchCommand(input)) {
            refreshMessagesAfterCommand(beforeSessionId);
            if (replContext.exitRequested()) {
                runner.quit();
            }
            return;
        }

        switchPage(TambouiPage.CHAT);
        appendMessage(new CliChatMessage(CliChatMessage.MessageKind.USER, input));
        activePage().scrollToBottom();

        processing = true;
        agentExecutor.submit(() -> {
            try {
                ChatStreamer.streamAnswer(agent, runtimeContext.replTurn(input));
            } catch (Exception ex) {
                TerminalOutput.println("[error] " + ex.getMessage());
            } finally {
                runner.runOnRenderThread(() -> processing = false);
            }
        });
    }

    private boolean dispatchCommand(String input) {
        for (ReplCommandHandler commandHandler : commandHandlers) {
            if (commandHandler instanceof InitCommandHandler) {
                continue;
            }
            if (commandHandler.matches(input)) {
                TerminalOutput.withTransientOutput(() -> commandHandler.handle(input, replContext));
                return true;
            }
        }
        return false;
    }

    private void bootstrapMessagesIfNeeded() {
        if (!messages.isEmpty() || runtimeContext.sessionContext().hasMessages()) {
            return;
        }
        appendTransientMessage(new CliChatMessage(
                CliChatMessage.MessageKind.SYSTEM,
                "# AgentScope\n\nWelcome to AgentScope.\n\nThis session keeps the same runtime context until you switch or reset it.\n\nUse `/help` for commands, `/new` for a fresh session, `/subagent` to inspect child agents."
        ));
    }

    private void appendOutputLine(OutputLine line) {
        CliChatMessage entry = classifyLine(line.text());
        if (line.transientOutput()) {
            appendTransientMessage(entry);
            activePage().scrollToBottom();
            return;
        }
        if (entry.kind() == CliChatMessage.MessageKind.ASSISTANT
                && !messages.isEmpty()
                && messages.get(messages.size() - 1).kind() == CliChatMessage.MessageKind.ASSISTANT) {
            CliChatMessage previous = messages.get(messages.size() - 1);
            CliChatMessage merged = new CliChatMessage(
                    previous.kind(),
                    previous.content() + "\n" + entry.content()
            );
            messages.set(messages.size() - 1, merged);
            runtimeContext.sessionContext().replaceLastMessage(merged);
            activePage().scrollToBottom();
            return;
        }
        appendMessage(entry);
        activePage().scrollToBottom();
    }

    private EventResult handleGlobalEvent(dev.tamboui.tui.event.Event event) {
        if (event instanceof KeyEvent keyEvent) {
            EventResult commandSuggestionResult = handleCommandSuggestionKey(keyEvent);
            if (commandSuggestionResult.isHandled()) {
                return commandSuggestionResult;
            }
            if (processing && keyEvent.isKey(KeyCode.ESCAPE)) {
                interruptCurrentResponse();
                return EventResult.HANDLED;
            }
            return activePage().handleKeyEvent(keyEvent);
        }
        if (event instanceof MouseEvent mouseEvent) {
            if (mouseEvent.kind() == MouseEventKind.SCROLL_UP
                    || mouseEvent.kind() == MouseEventKind.SCROLL_DOWN) {
                return activePage().handleMouseEvent(mouseEvent);
            }
            return EventResult.UNHANDLED;
        }
        return EventResult.UNHANDLED;
    }

    private EventResult handleCommandSuggestionKey(KeyEvent event) {
        if (processing) {
            return EventResult.UNHANDLED;
        }
        List<String> matches = matchingCommands(inputState.text());
        if (matches.isEmpty()) {
            commandSuggestionIndex = 0;
            return EventResult.UNHANDLED;
        }
        commandSuggestionIndex = Math.min(commandSuggestionIndex, matches.size() - 1);
        if (event.isKey(KeyCode.UP)) {
            commandSuggestionIndex = Math.max(0, commandSuggestionIndex - 1);
            return EventResult.HANDLED;
        }
        if (event.isKey(KeyCode.DOWN)) {
            commandSuggestionIndex = Math.min(matches.size() - 1, commandSuggestionIndex + 1);
            return EventResult.HANDLED;
        }
        if (event.isKey(KeyCode.TAB)) {
            inputState.setText(matches.get(commandSuggestionIndex));
            inputState.moveCursorToEnd();
            clearPastedInputCache();
            return EventResult.HANDLED;
        }
        return EventResult.UNHANDLED;
    }

    private void interruptCurrentResponse() {
        agent.interrupt(new UserMessage("用户已取消操作"));
        appendMessage(new CliChatMessage(
                CliChatMessage.MessageKind.META,
                "Interrupted current response."
        ));
    }

    private CliChatMessage classifyLine(String line) {
        if (line == null || line.isBlank()) {
            return new CliChatMessage(CliChatMessage.MessageKind.ASSISTANT, "");
        }
        if (line.startsWith("[tool]")) {
            return new CliChatMessage(
                    CliChatMessage.MessageKind.TOOL,
                    TambouiMarkupSupport.renderToolMessage(
                            runtimeContext.configurationContext().userWorkspace(),
                            line
                    )
            );
        }
        if (line.startsWith("[tool-result:fail]") || line.startsWith("[error]")) {
            return new CliChatMessage(CliChatMessage.MessageKind.ERROR, line);
        }
        if (line.startsWith("[paste]")) {
            return new CliChatMessage(CliChatMessage.MessageKind.META, line);
        }
        if (line.startsWith("[done]")) {
            return new CliChatMessage(CliChatMessage.MessageKind.META, line);
        }
        return new CliChatMessage(CliChatMessage.MessageKind.ASSISTANT, line);
    }

    private void appendMessage(CliChatMessage message) {
        messages.add(message);
        runtimeContext.sessionContext().appendMessage(message);
    }

    private void startSpecialPromptTurn(String visibleInput, String actualPrompt) {
        switchPage(TambouiPage.CHAT);
        appendMessage(new CliChatMessage(CliChatMessage.MessageKind.USER, visibleInput));
        activePage().scrollToBottom();

        processing = true;
        agentExecutor.submit(() -> {
            try {
                ChatStreamer.streamAnswer(agent, runtimeContext.replTurn(actualPrompt));
            } catch (Exception ex) {
                TerminalOutput.println("[error] " + ex.getMessage());
            } finally {
                runner.runOnRenderThread(() -> processing = false);
            }
        });
    }

    private void appendTransientMessage(CliChatMessage message) {
        messages.add(message);
    }

    private void loadMessagesFromSession() {
        messages.clear();
        messages.addAll(runtimeContext.sessionContext().messages());
    }

    private void refreshMessagesAfterCommand(String beforeSessionId) {
        String currentSessionId = runtimeContext.sessionContext().sessionId();
        if (!Objects.equals(beforeSessionId, currentSessionId)) {
            loadMessagesFromSession();
            bootstrapMessagesIfNeeded();
            switchPage(TambouiPage.CHAT);
            chatPage().forceScrollToBottom();
        }
    }

    private boolean handleLocalPageCommand(String input) {
        String normalized = input.trim().toLowerCase();
        return switch (normalized) {
            case "/chat", "/page chat" -> {
                switchPage(TambouiPage.CHAT);
                yield true;
            }
            case "/resume", "/page resume" -> {
                switchPage(TambouiPage.RESUME);
                yield true;
            }
            case "/sessions", "/page sessions" -> {
                switchPage(TambouiPage.SESSIONS);
                yield true;
            }
            case "/help", "/page help", "/page" -> {
                switchPage(TambouiPage.HELP);
                yield true;
            }
            default -> false;
        };
    }

    private TambouiPageView activePage() {
        return pages.get(currentPage);
    }

    private TambouiChatPage chatPage() {
        return (TambouiChatPage) pages.get(TambouiPage.CHAT);
    }

    private void switchPage(TambouiPage page) {
        currentPage = page;
        activePage().onPageActivated();
    }

    private void resumeSessionFromPage(String sessionId) {
        if (!runtimeContext.sessionContext().resumeSession(sessionId)) {
            appendMessage(new CliChatMessage(
                    CliChatMessage.MessageKind.ERROR,
                    "Unable to resume session: " + sessionId
            ));
            switchPage(TambouiPage.CHAT);
            return;
        }
        loadMessagesFromSession();
        bootstrapMessagesIfNeeded();
        switchPage(TambouiPage.CHAT);
        chatPage().forceScrollToBottom();
    }

    private Map<TambouiPage, TambouiPageView> createPages() {
        Map<TambouiPage, TambouiPageView> pageMap = new EnumMap<>(TambouiPage.class);
        pageMap.put(TambouiPage.CHAT, new TambouiChatPage(
                () -> runtimeContext.sessionContext().displaySessionId(),
                () -> List.copyOf(messages),
                () -> processing,
                spinnerState
        ));
        pageMap.put(TambouiPage.RESUME, new TambouiResumePage(
                () -> runtimeContext.sessionContext().resumableSessions(),
                this::resumeSessionFromPage
        ));
        pageMap.put(TambouiPage.SESSIONS, new TambouiSessionsPage(
                () -> runtimeContext.sessionContext().displaySessionId(),
                () -> runtimeContext.sessionContext().resumableSessions()
        ));
        pageMap.put(TambouiPage.HELP, new TambouiHelpPage());
        return pageMap;
    }

    private List<String> createCommandSuggestions() {
        LinkedHashSet<String> commands = new LinkedHashSet<>();
        commands.addAll(ChatInputController.commands());
        commands.add("/chat");
        commands.add("/init");
        commands.add("/config");
        commands.add("/sessions");
        commands.add("/resume");
        commands.add("/help");
        commands.add("/page chat");
        commands.add("/page resume");
        commands.add("/page sessions");
        commands.add("/page help");
        return List.copyOf(commands);
    }

    private List<String> matchingCommands(String rawInput) {
        if (rawInput == null) {
            return List.of();
        }
        String input = rawInput.stripLeading();
        if (!input.startsWith("/")) {
            return List.of();
        }
        return commandSuggestions.stream()
                .filter(command -> command.startsWith(input))
                .limit(MAX_COMMAND_SUGGESTIONS)
                .toList();
    }

    private Bindings createBindings() {
        return BindingSets.intellij()
                .toBuilder()
                .unbind(Actions.FOCUS_NEXT)
                .unbind(Actions.FOCUS_PREVIOUS)
                .build();
    }

    private String collapsePastedInput(String pastedText) {
        if (pastedText == null || pastedText.isEmpty()) {
            return "";
        }
        if (!shouldCollapsePastedInput(pastedText)) {
            return pastedText;
        }
        pastedInputCounter++;
        String placeholder = buildPastedInputPlaceholder(pastedText, pastedInputCounter);
        pastedInputTexts.put(placeholder, pastedText);
        return placeholder;
    }

    private boolean shouldCollapsePastedInput(String text) {
        return text.length() > PASTE_SUMMARY_THRESHOLD || text.contains("\n") || text.contains("\r");
    }

    private String buildPastedInputPlaceholder(String text, int index) {
        int lineCount = countPastedLines(text);
        if (lineCount > 1) {
            return "[Pasted text #" + index + " +" + (lineCount - 1) + " lines]";
        }
        return "[Pasted text #" + index + " +" + Math.max(0, text.length() - PASTE_SUMMARY_THRESHOLD) + " chars]";
    }

    private int countPastedLines(String text) {
        return text.split("\\R", -1).length;
    }

    private String expandPastedInput(String displayedText) {
        String expanded = displayedText == null ? "" : displayedText;
        for (Map.Entry<String, String> entry : pastedInputTexts.entrySet()) {
            expanded = expanded.replace(entry.getKey(), entry.getValue());
        }
        return expanded;
    }

    private void clearPastedInputCache() {
        pastedInputTexts.clear();
        pastedInputCounter = 0;
    }

}
