package com.wenting.agent.agentscope.agent.tool;

import io.agentscope.core.message.ToolResultBlock;
import io.agentscope.core.tool.Tool;
import io.agentscope.core.tool.ToolParam;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class LineEditTool {

    private final Path baseDir;

    public LineEditTool(Path baseDir) {
        this.baseDir = baseDir.toAbsolutePath().normalize();
    }

    @Tool(
            name = "edit_file_lines",
            description = "Edit a workspace file by line numbers. Supports replacing, inserting before, inserting after, and deleting specific line ranges."
    )
    public Mono<ToolResultBlock> editFileLines(
            @ToolParam(name = "file_path", description = "Target file path relative to the workspace", required = true)
            String filePath,
            @ToolParam(name = "operation", description = "One of: replace, insert_before, insert_after, delete", required = true)
            String operation,
            @ToolParam(name = "start_line", description = "1-based inclusive start line number", required = true)
            Integer startLine,
            @ToolParam(name = "end_line", description = "1-based inclusive end line number", required = true)
            Integer endLine,
            @ToolParam(name = "new_content", description = "Replacement or inserted text. Required for replace, insert_before, and insert_after. Ignored for delete.", required = false)
            String newContent
    ) {
        try {
            Path targetPath = resolveTargetPath(filePath);
            String normalizedOperation = normalizeOperation(operation);
            validateInputs(normalizedOperation, startLine, endLine, newContent);
            return Mono.just(editLines(targetPath, normalizedOperation, startLine, endLine, newContent));
        } catch (IllegalArgumentException ex) {
            return Mono.just(ToolResultBlock.error(ex.getMessage()));
        } catch (IOException ex) {
            return Mono.just(ToolResultBlock.error("line edit failed: " + ex.getMessage()));
        }
    }

    private Path resolveTargetPath(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("file_path must not be blank");
        }
        Path targetPath = baseDir.resolve(filePath).normalize();
        if (!targetPath.startsWith(baseDir)) {
            throw new IllegalArgumentException("file_path must stay within the workspace");
        }
        if (!Files.exists(targetPath)) {
            throw new IllegalArgumentException("file does not exist: " + baseDir.relativize(targetPath));
        }
        if (!Files.isRegularFile(targetPath)) {
            throw new IllegalArgumentException("file_path must point to a regular file");
        }
        return targetPath;
    }

    private String normalizeOperation(String operation) {
        if (operation == null || operation.isBlank()) {
            throw new IllegalArgumentException("operation must not be blank");
        }
        String normalized = operation.trim().toLowerCase();
        if (!List.of("replace", "insert_before", "insert_after", "delete").contains(normalized)) {
            throw new IllegalArgumentException("operation must be one of: replace, insert_before, insert_after, delete");
        }
        return normalized;
    }

    private void validateInputs(String operation, Integer startLine, Integer endLine, String newContent) {
        if (startLine == null || startLine < 1) {
            throw new IllegalArgumentException("start_line must be greater than 0");
        }
        if (endLine == null || endLine < 1) {
            throw new IllegalArgumentException("end_line must be greater than 0");
        }
        if (endLine < startLine) {
            throw new IllegalArgumentException("end_line must be greater than or equal to start_line");
        }
        if (!"delete".equals(operation) && newContent == null) {
            throw new IllegalArgumentException("new_content must not be null for operation " + operation);
        }
    }

    private ToolResultBlock editLines(
            Path targetPath,
            String operation,
            int startLine,
            int endLine,
            String newContent
    ) throws IOException {
        String original = Files.readString(targetPath, StandardCharsets.UTF_8);
        String newline = detectNewline(original);
        List<String> originalLines = splitLines(original);
        if (!originalLines.isEmpty() && endLine > originalLines.size()) {
            throw new IllegalArgumentException(
                    "line range exceeds file length: file has " + originalLines.size() + " line(s)"
            );
        }
        if (originalLines.isEmpty() && !"insert_before".equals(operation) && !"insert_after".equals(operation)) {
            throw new IllegalArgumentException("file is empty; only insert operations are allowed");
        }

        List<String> updatedLines = new ArrayList<>();
        List<String> replacementLines = splitReplacementLines(newContent == null ? "" : newContent);

        switch (operation) {
            case "replace" -> {
                updatedLines.addAll(originalLines.subList(0, startLine - 1));
                updatedLines.addAll(replacementLines);
                updatedLines.addAll(originalLines.subList(endLine, originalLines.size()));
            }
            case "insert_before" -> {
                int insertIndex = Math.min(startLine - 1, originalLines.size());
                updatedLines.addAll(originalLines.subList(0, insertIndex));
                updatedLines.addAll(replacementLines);
                updatedLines.addAll(originalLines.subList(insertIndex, originalLines.size()));
            }
            case "insert_after" -> {
                int insertIndex = Math.min(endLine, originalLines.size());
                updatedLines.addAll(originalLines.subList(0, insertIndex));
                updatedLines.addAll(replacementLines);
                updatedLines.addAll(originalLines.subList(insertIndex, originalLines.size()));
            }
            case "delete" -> {
                updatedLines.addAll(originalLines.subList(0, startLine - 1));
                updatedLines.addAll(originalLines.subList(endLine, originalLines.size()));
            }
            default -> throw new IllegalArgumentException("unsupported operation: " + operation);
        }

        String updatedContent = String.join(newline, updatedLines);
        if (!updatedLines.isEmpty() && endsWithNewline(original)) {
            updatedContent += newline;
        }
        Files.writeString(targetPath, updatedContent, StandardCharsets.UTF_8);

        String relativePath = baseDir.relativize(targetPath).toString().replace('\\', '/');
        return ToolResultBlock.text(
                "Edited " + relativePath
                        + " using operation " + operation
                        + " lines " + startLine + "-" + endLine
                        + " with " + replacementLines.size() + " replacement line(s)."
        );
    }

    private List<String> splitLines(String content) {
        if (content.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> lines = new ArrayList<>(List.of(content.split("\\R", -1)));
        if (endsWithNewline(content) && !lines.isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        return lines;
    }

    private List<String> splitReplacementLines(String newContent) {
        if (newContent.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> lines = new ArrayList<>(List.of(newContent.split("\\R", -1)));
        if (endsWithNewline(newContent) && !lines.isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        return lines;
    }

    private boolean endsWithNewline(String text) {
        return text.endsWith("\n") || text.endsWith("\r");
    }

    private String detectNewline(String content) {
        return content.contains("\r\n") ? "\r\n" : "\n";
    }
}
