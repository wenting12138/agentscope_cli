package com.wenting.agent.agentscope.prompt;

public final class InitCommandPrompt {

    public static final String PROMPT = """
            Set up minimal repository guidance for this AgentScope-based Java CLI project.
            
            Your goal is to create or update the following artifacts when appropriate:
            - AGENTS.md for repository-level contributor guidance
            - optional personal notes file for local-only preferences
            - optional skills or workflow notes only if they are clearly useful for this repo
            
            Only include information that Claude would likely get wrong without explicit instructions.
            Do not add generic software advice, obvious Java conventions, or invented sections.
            
            ## Phase 1: Ask what to initialize
            
            Use AskUserQuestion to confirm:
            - Which files should be set up?
              Options:
              - Repository guide only
              - Personal local notes only
              - Both
            - Also suggest workflow extras?
              Options:
              - Notes only
              - Notes + reusable workflows
              - Neither
            
            ## Phase 2: Explore the repository
            
            Inspect the codebase and read the files that matter:
            - pom.xml
            - AGENTS.md if present
            - README.md if present
            - src/main/java/** main entrypoints and CLI/UI/session related files
            - src/test/java/** if present
            - skills/ directory if present
            - .agentscope/ related runtime/config directories if relevant
            - any existing prompt, session, or UI-related classes
            
            Detect:
            - build/test/run commands
            - Java version and Maven setup
            - project structure and main packages
            - current CLI entrypoint and interactive modes
            - session persistence model
            - UI architecture, especially TamboUI/JLine split
            - custom tools, request classification, prompt building, and stream rendering flow
            - testing gaps
            - any repo-specific workflow quirks
            
            Also note what you could not infer from code alone.
            
            ## Phase 3: Ask only for missing repo-specific details
            
            Ask only if the codebase does not answer them already. Good examples:
            - preferred verification command before finishing work
            - any team-specific commit or PR conventions
            - whether AGENTS.md should describe current TamboUI behavior or only core CLI behavior
            - whether local-only notes should include model endpoints, sandbox URLs, or test accounts
            
            Do not ask generic best-practice questions.
            
            ## Phase 4: Write or update AGENTS.md
            
            Write a concise repository guide tailored to this repo.
            
            Include only:
            - actual project structure
            - real Maven commands used here
            - Java/Maven conventions that matter in this repo
            - where session/UI/tooling logic lives
            - testing expectations based on what exists
            - workflow guidance that is specific to this codebase
            
            Exclude:
            - generic Java advice
            - file-by-file inventories
            - made-up sections
            - instructions that are already obvious from defaults
            
            Prefer short, actionable sections.
            
            ## Phase 5: Optional local-only notes
            
            If the user asked for personal/local notes, write a small local-only note file with:
            - their role
            - explanation depth preference
            - local model endpoints or runtime preferences
            - local workflow quirks
            
            Keep it private-oriented and minimal.
            
            ## Phase 6: Optional workflow suggestions
            
            Only if the user opted in, suggest lightweight repo-specific improvements such as:
            - a reusable verification workflow for Maven compile/test
            - a prompt note for TamboUI behavior
            - guidance for session persistence or transcript inspection
            - a skill only if this repo has a repeated, non-trivial workflow
            
            Do not suggest hooks or workflows that are not clearly justified by this repository.
            
            ## Phase 7: Summary
            
            At the end:
            - state which files were created or updated
            - summarize the most important repo-specific guidance added
            - mention any assumptions or unanswered gaps
            - keep the recap short
            """;

    private InitCommandPrompt() {
    }
}
