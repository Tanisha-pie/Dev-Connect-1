package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillResolver skillResolver) {
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperById(Long developerId) {
        Developer developer = findDeveloperOrThrow(developerId);
        return DeveloperResponseDTO.from(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill, String name, int count) {
        if (skill == null || skill.isBlank()) {
            throw new BadRequestException("Skill query parameter must not be blank");
        }

        List<Developer> matches = (name != null && !name.isBlank())
                ? developerRepository.getDeveloperBySkillAndName(skill.trim(), name.trim())
                : developerRepository.getDeveloperBySkill(skill.trim());

        var stream = matches.stream();
        if (count > 0) {
            stream = stream.limit(count);
        }
        return stream.map(DeveloperResponseDTO::from).toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO dto) {
        String normalizedEmail = dto.getEmail().trim();
        String normalizedPhone = dto.getPhoneNumber().trim();

        if (developerRepository.existsByEmailIgnoreCaseOrPhoneNumber(normalizedEmail, normalizedPhone)) {
            throw new DuplicateResourceException("A developer with this email or phone number already exists");
        }

        Developer newDeveloper = new Developer();
        newDeveloper.setName(dto.getName().trim());
        newDeveloper.setEmail(normalizedEmail);
        newDeveloper.setPhoneNumber(normalizedPhone);
        newDeveloper.setBio(dto.getBio().trim());
        newDeveloper.setLinkedInURL(dto.getLinkedInUrl());
        newDeveloper.setGitHubURL(dto.getGithubUrl());
        newDeveloper.setYearsOfExperience(dto.getYearsOfExperience());

        if (dto.getSkillIds() != null || dto.getSkills() != null) {
            List<Skill> resolvedSkills = skillResolver.resolveSkills(dto.getSkillIds(), dto.getSkills());
            newDeveloper.setSkills(resolvedSkills);
        }

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO dto) {
        Developer existing = findDeveloperOrThrow(developerId);

        String normalizedEmail = dto.getEmail().trim();
        String normalizedPhone = dto.getPhoneNumber().trim();
        validateUniqueIdentityForUpdate(developerId, normalizedEmail, normalizedPhone);

        existing.setName(dto.getName().trim());
        existing.setEmail(normalizedEmail);
        existing.setPhoneNumber(normalizedPhone);
        existing.setBio(dto.getBio().trim());
        existing.setGitHubURL(dto.getGithubUrl());
        existing.setLinkedInURL(dto.getLinkedInUrl());
        existing.setYearsOfExperience(dto.getYearsOfExperience());

        List<Skill> resolvedSkills = skillResolver.resolveSkills(dto.getSkillIds(), dto.getSkills());
        existing.setSkills(resolvedSkills);

        Developer saved = developerRepository.saveAndFlush(existing);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO dto) {
        Developer existing = findDeveloperOrThrow(developerId);

        if (dto.hasName()) {
            if (dto.getName() == null || dto.getName().isBlank()) {
                throw new BadRequestException("Name cannot be null or blank");
            }
            existing.setName(dto.getName().trim());
        }

        if (dto.hasEmail()) {
            if (dto.getEmail() == null || dto.getEmail().isBlank()) {
                throw new BadRequestException("Email cannot be null or blank");
            }
            String normalizedEmail = dto.getEmail().trim();
            if (developerRepository.existsByEmailIgnoreCaseAndDeveloperIdNot(normalizedEmail, developerId)) {
                throw new DuplicateResourceException("A developer with this email already exists");
            }
            existing.setEmail(normalizedEmail);
        }

        if (dto.hasPhoneNumber()) {
            if (dto.getPhoneNumber() == null || dto.getPhoneNumber().isBlank()) {
                throw new BadRequestException("Phone number cannot be null or blank");
            }
            String normalizedPhone = dto.getPhoneNumber().trim();
            if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(normalizedPhone, developerId)) {
                throw new DuplicateResourceException("A developer with this phone number already exists");
            }
            existing.setPhoneNumber(normalizedPhone);
        }

        if (dto.hasBio()) {
            if (dto.getBio() == null || dto.getBio().isBlank()) {
                throw new BadRequestException("Bio cannot be null or blank");
            }
            existing.setBio(dto.getBio().trim());
        }

        if (dto.hasGithubUrl()) {
            existing.setGitHubURL(dto.getGithubUrl());
        }

        if (dto.hasLinkedInUrl()) {
            existing.setLinkedInURL(dto.getLinkedInUrl());
        }

        if (dto.hasYearsOfExperience()) {
            existing.setYearsOfExperience(dto.getYearsOfExperience());
        }

        if (dto.hasSkillIds() || dto.hasSkills()) {
            List<Skill> resolvedSkills = skillResolver.resolveSkills(dto.getSkillIds(), dto.getSkills());
            existing.setSkills(resolvedSkills);
        }

        Developer saved = developerRepository.saveAndFlush(existing);
        return DeveloperResponseDTO.from(saved);
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
    }

    private void validateUniqueIdentityForUpdate(Long developerId, String email, String phoneNumber) {
        if (developerRepository.existsByEmailIgnoreCaseAndDeveloperIdNot(email, developerId)) {
            throw new DuplicateResourceException("A developer with this email already exists");
        }
        if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, developerId)) {
            throw new DuplicateResourceException("A developer with this phone number already exists");
        }
    }
}
