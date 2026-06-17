package com.wenting.agent.agentscope.agent;

import io.agentscope.core.skill.repository.AgentSkillRepository;
import io.agentscope.core.skill.repository.FileSystemSkillRepository;

import java.nio.file.Files;
import java.nio.file.Path;

public final class SkillRepositoryFactory {

    private SkillRepositoryFactory() {
    }

    public static AgentSkillRepository build(String skillsDir) {
        Path path = Path.of(skillsDir);
        if (!Files.isDirectory(path)) {
            return null;
        }
        return new FileSystemSkillRepository(path, false);
    }
}
