package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Resolves skill names to persisted Skill entities, creating missing skills as needed.
 */
@Component
public class SkillResolver {

    private final SkillRepository skillRepository;

    public SkillResolver(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    /**
     * Resolves a list of skill names into persisted Skill entities.
     * Returns null if input is null (useful for distinguishing omitted fields in PATCH).
     */
    public List<Skill> resolveSkills(List<String> skillNames) {
        if (skillNames == null) {
            return null;
        }
        Map<String, String> uniqueNames = new LinkedHashMap<>();
        for (String rawName : skillNames) {
            if (rawName != null && !rawName.isBlank()) {
                String trimmed = rawName.trim();
                uniqueNames.putIfAbsent(trimmed.toLowerCase(), trimmed);
            }
        }
        List<Skill> resolved = new ArrayList<>();
        for (String name : uniqueNames.values()) {
            Skill skill = skillRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> skillRepository.save(new Skill(name)));
            resolved.add(skill);
        }
        return resolved;
    }
}

