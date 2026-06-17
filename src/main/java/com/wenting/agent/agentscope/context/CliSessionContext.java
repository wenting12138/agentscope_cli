package com.wenting.agent.agentscope.context;

import io.agentscope.core.agent.RuntimeContext;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class CliSessionContext {

    private final String userId;
    private final Path userWorkspace;
    private final CliSessionStore sessionStore;
    private final LinkedHashSet<String> knownSessionIds;
    private final List<CliChatMessage> messages;
    private String sessionId;

    public CliSessionContext(String userId, Path userWorkspace, String sessionId, CliSessionStore sessionStore) {
        this.userId = userId;
        this.userWorkspace = userWorkspace;
        this.sessionStore = sessionStore;
        this.knownSessionIds = new LinkedHashSet<>();
        this.messages = new ArrayList<>();

        CliSessionSnapshot snapshot = sessionStore.load(sessionId);
        this.sessionId = snapshot.currentSessionId();
        this.knownSessionIds.addAll(snapshot.sessionIds());
        if (this.sessionId != null && !this.sessionId.isBlank()) {
            this.knownSessionIds.add(this.sessionId);
            this.messages.addAll(sessionStore.loadMessages(this.sessionId));
        }
    }

    public RuntimeContext runtimeContext() {
        ensureSession();
        return RuntimeContext.builder()
                .sessionId(sessionId)
                .userId(userId)
                .build();
    }

    public String userId() {
        return userId;
    }

    public Path userWorkspace() {
        return userWorkspace;
    }

    public String sessionId() {
        return sessionId;
    }

    public String displaySessionId() {
        return sessionId == null || sessionId.isBlank() ? "(not started)" : sessionId;
    }

    public void ensureSession() {
        if (sessionId != null && !sessionId.isBlank()) {
            return;
        }
        sessionId = UUID.randomUUID().toString();
        knownSessionIds.add(sessionId);
        persist();
    }

    public void resetSession() {
        sessionId = UUID.randomUUID().toString();
        knownSessionIds.add(sessionId);
        messages.clear();
        persist();
    }

    public void useSession(String sessionId) {
        this.sessionId = sessionId;
        knownSessionIds.add(sessionId);
        messages.clear();
        messages.addAll(sessionStore.loadMessages(sessionId));
        persist();
    }

    public List<String> resumableSessionIds() {
        return List.copyOf(knownSessionIds);
    }

    public List<CliSessionSummary> resumableSessions() {
        return knownSessionIds.stream()
                .filter(sessionStore::matchesWorkspace)
                .map(sessionStore::loadSummary)
                .toList();
    }

    public boolean resumeSession(String targetSessionId) {
        if (targetSessionId == null || targetSessionId.isBlank()) {
            return false;
        }
        if (!knownSessionIds.contains(targetSessionId) || !sessionStore.matchesWorkspace(targetSessionId)) {
            return false;
        }
        sessionId = targetSessionId;
        messages.clear();
        messages.addAll(sessionStore.loadMessages(targetSessionId));
        persist();
        return true;
    }

    public List<CliChatMessage> messages() {
        return List.copyOf(messages);
    }

    public boolean hasMessages() {
        return !messages.isEmpty();
    }

    public void appendMessage(CliChatMessage message) {
        ensureSession();
        messages.add(message);
        persistMessages();
    }

    public void replaceLastMessage(CliChatMessage message) {
        ensureSession();
        if (messages.isEmpty()) {
            messages.add(message);
        } else {
            messages.set(messages.size() - 1, message);
        }
        persistMessages();
    }

    public void clearMessages() {
        messages.clear();
        persistMessages();
    }

    private void persist() {
        sessionStore.save(sessionId, List.copyOf(knownSessionIds));
        persistMessages();
    }

    private void persistMessages() {
        if (sessionId == null || sessionId.isBlank()) {
            return;
        }
        sessionStore.saveMessages(sessionId, List.copyOf(messages));
    }
}
