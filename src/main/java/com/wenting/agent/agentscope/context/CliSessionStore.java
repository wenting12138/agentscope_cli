package com.wenting.agent.agentscope.context;

import com.alibaba.fastjson2.JSON;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class CliSessionStore {

    private final Path filePath;
    private final Path transcriptDirectory;
    private final String userWorkspaceKey;

    public CliSessionStore(Path sysWorkspace, Path userWorkspace, String userId) {
        Path directory = sysWorkspace.resolve("sessions");
        this.filePath = directory.resolve(sanitizeUserId(userId) + ".json");
        this.transcriptDirectory = directory.resolve(sanitizeUserId(userId));
        this.userWorkspaceKey = normalizeWorkspaceKey(userWorkspace);
    }

    public CliSessionSnapshot load(String fallbackSessionId) {
        boolean lazyStartup = fallbackSessionId == null || fallbackSessionId.isBlank();
        if (!Files.exists(filePath)) {
            return lazyStartup
                    ? CliSessionSnapshot.empty()
                    : CliSessionSnapshot.withSingleSession(fallbackSessionId);
        }

        try {
            String json = Files.readString(filePath, StandardCharsets.UTF_8);
            SessionIndexDocument document = JSON.parseObject(json, SessionIndexDocument.class);
            String currentSessionId = document == null ? null : document.currentSessionId;
            List<String> sessionIds = document == null || document.sessionIds == null ? List.of() : document.sessionIds;
            String resolvedCurrent;
            if (lazyStartup) {
                resolvedCurrent = null;
            } else {
                resolvedCurrent = currentSessionId == null || currentSessionId.isBlank()
                        ? fallbackSessionId
                        : currentSessionId;
            }
            LinkedHashSet<String> normalized = new LinkedHashSet<>(sessionIds);
            if (resolvedCurrent != null && !resolvedCurrent.isBlank()) {
                normalized.add(resolvedCurrent);
            }
            if (normalized.isEmpty() && fallbackSessionId != null && !fallbackSessionId.isBlank()) {
                normalized.add(fallbackSessionId);
                resolvedCurrent = fallbackSessionId;
            }
            return new CliSessionSnapshot(resolvedCurrent, new ArrayList<>(normalized));
        } catch (IOException | IllegalArgumentException ignored) {
            return fallbackSessionId == null || fallbackSessionId.isBlank()
                    ? CliSessionSnapshot.empty()
                    : CliSessionSnapshot.withSingleSession(fallbackSessionId);
        }
    }

    public void save(String currentSessionId, List<String> sessionIds) {
        try {
            Files.createDirectories(filePath.getParent());
            SessionIndexDocument document = new SessionIndexDocument();
            document.currentSessionId = currentSessionId;
            document.sessionIds = sessionIds.stream()
                    .filter(sessionId -> sessionId != null && !sessionId.isBlank())
                    .toList();
            Files.writeString(filePath, JSON.toJSONString(document), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // Session persistence is best-effort.
        }
    }

    public List<CliChatMessage> loadMessages(String sessionId) {
        Path transcriptPath = transcriptPath(sessionId);
        if (!Files.exists(transcriptPath)) {
            return List.of();
        }

        try {
            String json = Files.readString(transcriptPath, StandardCharsets.UTF_8);
            TranscriptDocument document = JSON.parseObject(json, TranscriptDocument.class);
            if (document == null || document.messages == null) {
                return List.of();
            }
            return List.copyOf(document.messages);
        } catch (IOException | RuntimeException ignored) {
            return List.of();
        }
    }

    public void saveMessages(String sessionId, List<CliChatMessage> messages) {
        Path transcriptPath = transcriptPath(sessionId);
        try {
            Files.createDirectories(transcriptDirectory);
            TranscriptDocument document = new TranscriptDocument();
            document.sessionId = sessionId;
            document.title = deriveTitle(messages);
            document.workspace = userWorkspaceKey;
            document.updatedAt = Instant.now().toString();
            document.messages = List.copyOf(messages);
            Files.writeString(transcriptPath, JSON.toJSONString(document), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // Session persistence is best-effort.
        }
    }

    public CliSessionSummary loadSummary(String sessionId) {
        Path transcriptPath = transcriptPath(sessionId);
        if (!Files.exists(transcriptPath)) {
            return new CliSessionSummary(sessionId, "(untitled session)", "", "");
        }
        try {
            String json = Files.readString(transcriptPath, StandardCharsets.UTF_8);
            TranscriptDocument document = JSON.parseObject(json, TranscriptDocument.class);
            if (document == null) {
                return new CliSessionSummary(sessionId, "(untitled session)", "", "");
            }
            String title = document.title == null || document.title.isBlank()
                    ? deriveTitle(document.messages == null ? List.of() : document.messages)
                    : document.title;
            String resolvedSessionId = document.sessionId == null || document.sessionId.isBlank()
                    ? sessionId
                    : document.sessionId;
            String updatedAt = resolveUpdatedAt(document, transcriptPath);
            String workspace = document.workspace == null || document.workspace.isBlank()
                    ? ""
                    : document.workspace;
            return new CliSessionSummary(resolvedSessionId, title, updatedAt, workspace);
        } catch (IOException | RuntimeException ignored) {
            return new CliSessionSummary(sessionId, "(untitled session)", "", "");
        }
    }

    public boolean matchesWorkspace(String sessionId) {
        CliSessionSummary summary = loadSummary(sessionId);
        if (summary.workspace() == null || summary.workspace().isBlank()) {
            return false;
        }
        return userWorkspaceKey.equals(normalizeWorkspaceKey(Path.of(summary.workspace())));
    }

    private String resolveUpdatedAt(TranscriptDocument document, Path transcriptPath) {
        if (document.updatedAt != null && !document.updatedAt.isBlank()) {
            return document.updatedAt;
        }
        try {
            FileTime lastModifiedTime = Files.getLastModifiedTime(transcriptPath);
            return lastModifiedTime.toInstant().toString();
        } catch (IOException ignored) {
            return "";
        }
    }

    private Path transcriptPath(String sessionId) {
        String safeSessionId = sanitizeUserId(sessionId);
        return transcriptDirectory.resolve(safeSessionId + ".json");
    }

    private String deriveTitle(List<CliChatMessage> messages) {
        for (CliChatMessage message : messages) {
            if (message.kind() == CliChatMessage.MessageKind.USER && !message.content().isBlank()) {
                return normalizeTitle(message.content());
            }
        }
        return "(untitled session)";
    }

    private String normalizeTitle(String rawTitle) {
        String singleLine = rawTitle.replace("\r", " ").replace("\n", " ").trim().replaceAll("\\s+", " ");
        return singleLine.isBlank() ? "(untitled session)" : singleLine;
    }

    private static String sanitizeUserId(String userId) {
        String value = userId == null || userId.isBlank() ? "default-user" : userId;
        return value.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static String normalizeWorkspaceKey(Path workspace) {
        if (workspace == null) {
            return "";
        }
        return workspace.toAbsolutePath().normalize().toString();
    }

    private static final class SessionIndexDocument {
        public String currentSessionId;
        public List<String> sessionIds;
    }

    private static final class TranscriptDocument {
        public String sessionId;
        public String title;
        public String workspace;
        public String updatedAt;
        public List<CliChatMessage> messages;
    }
}
