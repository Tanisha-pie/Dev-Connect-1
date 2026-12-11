package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared helper for resolving Skill entities from IDs and/or skill names.
 */
@Component
public class SkillResolver {

    private static final String DEFAULT_CATEGORY = "General";

    private final SkillRepository skillRepository;

    public SkillResolver(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    /**
     * Resolves a deduplicated list of Skill entities from optional IDs and optional names.
     * Throws ResourceNotFoundException if any requested skill ID does not exist.
     */
    public List<Skill> resolveSkills(List<Long> skillIds, List<String> skillNames) {
        Map<Long, Skill> resolved = new LinkedHashMap<>();

        if (skillIds != null) {
            for (Long skillId : skillIds) {
                if (skillId == null) {
                    throw new BadRequestException("Skill ID must not be null");
                }
                Skill skill = skillRepository.findById(skillId)
                        .orElseThrow(() -> new ResourceNotFoundException("Skill not found with id: " + skillId));
                resolved.put(skill.getId(), skill);
            }
        }

        if (skillNames != null) {
            for (String rawName : skillNames) {
                if (rawName == null || rawName.isBlank()) {
                    throw new BadRequestException("Skill name must not be blank");
                }
                String trimmed = rawName.trim();
                Skill skill = skillRepository.findByNameIgnoreCase(trimmed)
                        .orElseGet(() -> skillRepository.save(new Skill(trimmed, DEFAULT_CATEGORY)));
                resolved.put(skill.getId(), skill);
            }
        }

        return new ArrayList<>(resolved.values());
    }
}
