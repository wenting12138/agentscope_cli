/*
 * Copyright 2024-2026 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.wenting.agent.agentscope.agent.tool;

import com.wenting.agent.agentscope.utils.FileToolUtils;
import io.agentscope.core.message.ToolResultBlock;
import io.agentscope.core.tool.Tool;
import io.agentscope.core.tool.ToolParam;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

/**
 * Text file writing tool.
 *
 * <p>Provides tools for manipulating text files, including:
 * <ul>
 *   <li>Creating new files</li>
 *   <li>Overwriting entire files</li>
 * </ul>
 *
 * <p>Security: When baseDir is specified, all file operations are restricted to that directory
 * to prevent unauthorized file access.
 */
public class WriteFileTool {

    private static final Logger logger = LoggerFactory.getLogger(WriteFileTool.class);

    /**
     * Base directory to restrict file access. If null, no restriction is applied.
     * This prevents path traversal attacks and unauthorized file access.
     */
    private final Path baseDir;

    /**
     * Creates a WriteFileTool with no base directory restriction.
     */
    public WriteFileTool() {
        this(null);
    }

    /**
     * Creates a WriteFileTool with a base directory restriction.
     *
     * @param baseDir The base directory to restrict file access to. If null, no restriction is applied.
     */
    public WriteFileTool(String baseDir) {
        this.baseDir = baseDir != null ? Paths.get(baseDir).toAbsolutePath().normalize() : null;
        if (this.baseDir != null) {
            logger.info("WriteFileTool initialized with base directory: {}", this.baseDir);
        } else {
            logger.info("WriteFileTool initialized without base directory restriction");
        }
    }

    /**
     * Create or overwrite an entire text file.
     *
     * @param filePath The target file path
     * @param content The full content to be written
     * @return The result of the writing operation
     */
    @Tool(
            name = "write_text_file",
            description =
                    "Create or overwrite a complete text file. Use this for creating new files or"
                            + " replacing an entire file. Do not use this for small line-range"
                            + " edits; use edit_file_lines instead.")
    public Mono<ToolResultBlock> writeTextFile(
            @ToolParam(name = "file_path", description = "The target file path") String filePath,
            @ToolParam(name = "content", description = "The full file content to be written") String content) {

        logger.debug(
                "write_text_file called: filePath='{}', contentLength={}",
                filePath,
                content != null ? content.length() : 0);

        return Mono.fromCallable(
                        () -> {
                            Path path;
                            try {
                                path = FileToolUtils.validatePath(filePath, baseDir);
                            } catch (Exception e) {
                                logger.warn(
                                        "Path validation failed for '{}': {}",
                                        filePath,
                                        e.getMessage());
                                return ToolResultBlock.error(e.getMessage());
                            }

                            if (!Files.exists(path)) {
                                logger.debug(
                                        "File does not exist, creating new file: {}", filePath);
                                Path parentDir = path.getParent();
                                if (parentDir != null && !Files.exists(parentDir)) {
                                    Files.createDirectories(parentDir);
                                    logger.debug("Created parent directories: {}", parentDir);
                                }
                                Files.writeString(path, content, StandardCharsets.UTF_8);
                                logger.info(
                                        "Successfully created and wrote to new file: {}", filePath);
                                return ToolResultBlock.text(
                                        String.format(
                                                "Create and write %s successfully.", filePath));
                            }

                            logger.debug("Overwriting entire file: {}", filePath);
                            Files.writeString(path, content, StandardCharsets.UTF_8);
                            logger.info("Successfully overwrote file: {}", filePath);

                            return ToolResultBlock.text(
                                    String.format("Overwrite %s successfully.", filePath));
                        })
                .onErrorResume(
                        e -> {
                            logger.error(
                                    "Error writing to file '{}': {}",
                                    filePath,
                                    e.getMessage(),
                                    e);
                            return Mono.just(ToolResultBlock.error("Error: " + e.getMessage()));
                        });
    }
}
