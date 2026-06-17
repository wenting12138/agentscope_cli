package com.wenting.agent.agentscope.request;

import java.util.ArrayList;
import java.util.List;

public final class RequestPromptFactory {

    private RequestPromptFactory() {
    }

    public static String build(RequestType requestType, String input) {
        if (input == null || input.isBlank()) {
            return input;
        }

        List<RequestPromptSection> sections = sections(requestType);
        if (sections.isEmpty()) {
            return input;
        }

        String promptPrefix = sections.stream()
                .map(RequestPromptSection::render)
                .reduce((left, right) -> left + "\n\n" + right)
                .orElse("");
        return promptPrefix + "\n\n[User request]\n" + input;
    }

    private static List<RequestPromptSection> sections(RequestType requestType) {
        List<RequestPromptSection> sections = new ArrayList<>();
        if (requestType == RequestType.WORKSPACE_CHANGE) {
            sections.add(new RequestPromptSection(
                    "Execution policy",
                    """
                    This request requires workspace changes.
                    Use file tools to create or update files before giving the final answer.
                    Do not use execute_shell_command to modify files for this request unless file tools are clearly insufficient.
                    Do not respond with full source code only in chat when the task is to build, implement, or modify something.
                    """
            ));
            sections.add(new RequestPromptSection(
                    "File strategy",
                    """
                    Prefer WriteFileTool for new files and full-file overwrites.
                    Prefer edit_file_lines for targeted edits inside existing files.
                    Before modifying any existing file, first inspect its current contents with ReadFileTool or view_text_file.
                    If the user did not provide a filename, choose a sensible filename yourself.
                    For a self-contained webpage or demo, prefer index.html unless another filename is more appropriate.
                    """
            ));
            sections.add(new RequestPromptSection(
                    "Completion",
                    """
                    After tool calls succeed, briefly summarize which files were created or changed.
                    """
            ));
        } else if (requestType == RequestType.READ_ONLY_EXPLANATION) {
            sections.add(new RequestPromptSection(
                    "Execution policy",
                    """
                    This request is explanation-oriented.
                    Prefer analysis and concise explanation.
                    Do not modify workspace files unless the user explicitly asks for file changes.
                    """
            ));
        }
        return sections;
    }
}
