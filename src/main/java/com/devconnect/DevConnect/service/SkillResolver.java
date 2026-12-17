package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class SkillResolver {
    private final SkillRepository skillRepository;

    public SkillResolver(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    public List<Skill> resolve(List<String> names) {
        if (names == null || names.isEmpty()) {
            return new ArrayList<>();
        }

        Map<String, Skill> resolved = new LinkedHashMap<>();
        for (String value : names) {
            if (value == null || value.isBlank()) {
                throw new BadRequestException("Skill names must be non-empty strings.");
            }
            String name = value.trim();
            String key = name.toLowerCase(Locale.ROOT);
            Skill skill = skillRepository.findByNameIgnoreCase(name).stream()
                    .findFirst()
                    .orElseGet(() -> skillRepository.save(new Skill(name, "General")));
            resolved.putIfAbsent(key, skill);
        }
        return new ArrayList<>(resolved.values());
    }
}
