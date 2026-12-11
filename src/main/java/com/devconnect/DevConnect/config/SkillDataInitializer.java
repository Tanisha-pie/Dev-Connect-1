package com.devconnect.DevConnect.config;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds a baseline catalog of skills on first startup when the skills table is empty,
 * so skillIds references work immediately alongside skill-name lookups.
 */
@Component
public class SkillDataInitializer implements CommandLineRunner {

    private final SkillRepository skillRepository;

    public SkillDataInitializer(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    public void run(String... args) {
        if (skillRepository.count() == 0) {
            skillRepository.saveAll(List.of(
                    new Skill("Java", "Backend"),
                    new Skill("Spring Boot", "Backend"),
                    new Skill("PostgreSQL", "Database"),
                    new Skill("Docker", "DevOps"),
                    new Skill("React", "Frontend"),
                    new Skill("Python", "Backend"),
                    new Skill("REST API", "Architecture"),
                    new Skill("Kubernetes", "DevOps")
            ));
        }
    }
}
