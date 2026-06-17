package com.wenting.agent.agentscope.agent.tool;

import io.agentscope.core.message.ToolResultBlock;
import io.agentscope.core.tool.Tool;
import io.agentscope.core.tool.ToolParam;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Stream;

public final class GrepTool {

    private static final int DEFAULT_MAX_RESULTS = 50;
    private static final int MAX_PREVIEW_LENGTH = 200;

    private final Path baseDir;

    public GrepTool(Path baseDir) {
        this.baseDir = baseDir.toAbsolutePath().normalize();
    }

    @Tool(
            name = "grep_files",
            description = "Search file contents recursively under the workspace using a regular expression pattern. Returns matching lines with file paths and line numbers."
    )
    public Mono<ToolResultBlock> grepFiles(
            @ToolParam(name = "pattern", description = "Java regular expression pattern to search for", required = true)
            String pattern,
            @ToolParam(name = "path", description = "File or directory path relative to the workspace. Defaults to the workspace root.", required = false)
            String path,
            @ToolParam(name = "glob", description = "Optional glob filter such as *.java or src/**/*.md", required = false)
            String glob,
            @ToolParam(name = "case_sensitive", description = "Whether the regular expression match is case sensitive. Default false.", required = false)
            Boolean caseSensitive,
            @ToolParam(name = "max_results", description = "Maximum number of matching lines to return. Default 50.", required = false)
            Integer maxResults
    ) {
        try {
            Pattern compiledPattern = compilePattern(pattern, caseSensitive);
            Path targetPath = resolveTargetPath(path);
            int resultLimit = normalizeMaxResults(maxResults);
            PathMatcher matcher = createMatcher(glob);
            return Mono.just(search(targetPath, compiledPattern, matcher, resultLimit));
        } catch (IllegalArgumentException ex) {
            return Mono.just(ToolResultBlock.error(ex.getMessage()));
        } catch (IOException ex) {
            return Mono.just(ToolResultBlock.error("grep failed: " + ex.getMessage()));
        }
    }

    private Pattern compilePattern(String pattern, Boolean caseSensitive) {
        if (pattern == null || pattern.isBlank()) {
            throw new IllegalArgumentException("pattern must not be blank");
        }
        try {
            int flags = Boolean.TRUE.equals(caseSensitive) ? 0 : Pattern.CASE_INSENSITIVE;
            return Pattern.compile(pattern, flags);
        } catch (PatternSyntaxException ex) {
            throw new IllegalArgumentException("invalid regex pattern: " + ex.getDescription(), ex);
        }
    }

    private Path resolveTargetPath(String path) {
        Path target = path == null || path.isBlank()
                ? baseDir
                : baseDir.resolve(path).normalize();
        if (!target.startsWith(baseDir)) {
            throw new IllegalArgumentException("path must stay within the workspace");
        }
        if (!Files.exists(target)) {
            throw new IllegalArgumentException("path does not exist: " + baseDir.relativize(target));
        }
        return target;
    }

    private int normalizeMaxResults(Integer maxResults) {
        if (maxResults == null) {
            return DEFAULT_MAX_RESULTS;
        }
        if (maxResults < 1) {
            throw new IllegalArgumentException("max_results must be greater than 0");
        }
        return Math.min(maxResults, 200);
    }

    private PathMatcher createMatcher(String glob) {
        if (glob == null || glob.isBlank()) {
            return null;
        }
        return FileSystems.getDefault().getPathMatcher("glob:" + glob);
    }

    private ToolResultBlock search(
            Path targetPath,
            Pattern pattern,
            PathMatcher matcher,
            int maxResults
    ) throws IOException {
        List<String> matches = new java.util.ArrayList<>();
        AtomicInteger scannedFiles = new AtomicInteger();

        try (Stream<Path> paths = Files.isDirectory(targetPath) ? Files.walk(targetPath) : Stream.of(targetPath)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> matcher == null || matcher.matches(baseDir.relativize(path)))
                    .forEach(path -> searchFile(path, pattern, maxResults, matches, scannedFiles));
        }

        if (matches.isEmpty()) {
            return ToolResultBlock.text(
                    "No matches found.\n"
                            + "pattern: " + pattern.pattern() + "\n"
                            + "path: " + baseDir.relativize(targetPath) + "\n"
                            + "scanned_files: " + scannedFiles.get()
            );
        }

        StringBuilder output = new StringBuilder();
        output.append("Found ").append(matches.size()).append(" match(es)")
                .append(" in ").append(scannedFiles.get()).append(" file(s).\n");
        for (String match : matches) {
            output.append(match).append('\n');
        }
        if (matches.size() >= maxResults) {
            output.append("Result limit reached: ").append(maxResults).append('\n');
        }
        return ToolResultBlock.text(output.toString().trim());
    }

    private void searchFile(
            Path path,
            Pattern pattern,
            int maxResults,
            List<String> matches,
            AtomicInteger scannedFiles
    ) {
        if (matches.size() >= maxResults) {
            return;
        }
        scannedFiles.incrementAndGet();
        List<String> lines;
        try {
            lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            return;
        }

        for (int i = 0; i < lines.size() && matches.size() < maxResults; i++) {
            String line = lines.get(i);
            Matcher matcher = pattern.matcher(line);
            if (!matcher.find()) {
                continue;
            }
            matches.add(formatMatch(path, i + 1, line));
        }
    }

    private String formatMatch(Path path, int lineNumber, String line) {
        String relativePath = baseDir.relativize(path).toString().replace('\\', '/');
        String text = line.length() > MAX_PREVIEW_LENGTH
                ? line.substring(0, MAX_PREVIEW_LENGTH) + "..."
                : line;
        return relativePath + ":" + lineNumber + ":" + text;
    }
}
