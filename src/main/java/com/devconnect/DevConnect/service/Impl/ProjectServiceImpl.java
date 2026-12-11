package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillResolver skillResolver) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long id) {
        return ProjectResponseDTO.from(findProjectOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new BadRequestException("Skill query parameter must not be blank");
        }
        return projectRepository.findBySkillName(skill.trim())
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer not found with id: " + developerId);
        }
        return projectRepository.findByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO dto) {
        Developer owner = findDeveloperOrThrow(dto.getOwnerId());
        String title = dto.getProjectTitle().trim();
        String githubUrl = trimToNull(dto.getGithubUrl());

        validateConflictsForCreate(title, owner.getDeveloperId(), githubUrl);

        Project project = new Project();
        project.setProjectTitle(title);
        project.setDescription(dto.getDescription().trim());
        project.setOwner(owner);
        project.setGithubUrl(githubUrl);

        List<Skill> techStack = skillResolver.resolveSkills(dto.getTechStackIds(), dto.getTechStack());
        project.setTechStack(techStack);

        syncMembers(project, owner, dto.getMembers());

        Project saved = projectRepository.saveAndFlush(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO dto) {
        Project existing = findProjectOrThrow(id);
        Developer owner = findDeveloperOrThrow(dto.getOwnerId());
        String title = dto.getProjectTitle().trim();
        String githubUrl = trimToNull(dto.getGithubUrl());

        validateConflictsForUpdate(id, title, owner.getDeveloperId(), githubUrl);

        existing.setProjectTitle(title);
        existing.setDescription(dto.getDescription().trim());
        existing.setOwner(owner);
        existing.setGithubUrl(githubUrl);

        List<Skill> techStack = skillResolver.resolveSkills(dto.getTechStackIds(), dto.getTechStack());
        existing.setTechStack(techStack);

        syncMembers(existing, owner, dto.getMembers());

        Project saved = projectRepository.saveAndFlush(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO dto) {
        Project existing = findProjectOrThrow(id);

        if (dto.hasProjectTitle()) {
            if (dto.getProjectTitle() == null || dto.getProjectTitle().isBlank()) {
                throw new BadRequestException("Project title cannot be null or blank");
            }
            existing.setProjectTitle(dto.getProjectTitle().trim());
        }

        if (dto.hasDescription()) {
            if (dto.getDescription() == null || dto.getDescription().isBlank()) {
                throw new BadRequestException("Description cannot be null or blank");
            }
            existing.setDescription(dto.getDescription().trim());
        }

        if (dto.hasOwnerId()) {
            if (dto.getOwnerId() == null) {
                throw new BadRequestException("Owner ID cannot be null");
            }
            Developer newOwner = findDeveloperOrThrow(dto.getOwnerId());
            existing.setOwner(newOwner);
        }

        if (dto.hasGithubUrl()) {
            existing.setGithubUrl(trimToNull(dto.getGithubUrl()));
        }

        validateConflictsForUpdate(
                id,
                existing.getProjectTitle(),
                existing.getOwner().getDeveloperId(),
                existing.getGithubUrl()
        );

        if (dto.hasTechStackIds() || dto.hasTechStack()) {
            List<Skill> techStack = skillResolver.resolveSkills(dto.getTechStackIds(), dto.getTechStack());
            existing.setTechStack(techStack);
        }

        if (dto.hasMembers()) {
            syncMembers(existing, existing.getOwner(), dto.getMembers());
        } else if (dto.hasOwnerId()) {
            ensureOwnerMembership(existing, existing.getOwner());
        }

        Project saved = projectRepository.saveAndFlush(existing);
        return ProjectResponseDTO.from(saved);
    }

    private Project findProjectOrThrow(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
    }

    private void validateConflictsForCreate(String title, Long ownerId, String githubUrl) {
        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperId(title, ownerId)) {
            throw new DuplicateResourceException("Owner already has a project with this title");
        }
        if (githubUrl != null && projectRepository.existsByGithubUrlIgnoreCase(githubUrl)) {
            throw new DuplicateResourceException("A project with this GitHub URL already exists");
        }
    }

    private void validateConflictsForUpdate(Long projectId, String title, Long ownerId, String githubUrl) {
        if (projectRepository.existsByProjectTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(title, ownerId, projectId)) {
            throw new DuplicateResourceException("Owner already has a project with this title");
        }
        if (githubUrl != null && projectRepository.existsByGithubUrlIgnoreCaseAndProjectIdNot(githubUrl, projectId)) {
            throw new DuplicateResourceException("A project with this GitHub URL already exists");
        }
    }

    private void syncMembers(Project project, Developer owner, List<ProjectMemberRequestDTO> requestedMembers) {
        Map<Long, ProjectMemberRole> desiredRoles = new LinkedHashMap<>();

        if (requestedMembers != null) {
            for (ProjectMemberRequestDTO memberReq : requestedMembers) {
                Long devId = memberReq.getDeveloperId();
                if (desiredRoles.containsKey(devId)) {
                    throw new DuplicateResourceException("Duplicate member developerId in request: " + devId);
                }
                ProjectMemberRole role = memberReq.getRole() != null
                        ? memberReq.getRole()
                        : (devId.equals(owner.getDeveloperId()) ? ProjectMemberRole.OWNER : ProjectMemberRole.CONTRIBUTOR);
                desiredRoles.put(devId, role);
            }
        }

        // Always keep the project owner present in members
        desiredRoles.putIfAbsent(owner.getDeveloperId(), ProjectMemberRole.OWNER);

        // Update existing members in-place and remove members no longer present
        Map<Long, ProjectMember> existingByDevId = new LinkedHashMap<>();
        Iterator<ProjectMember> iterator = project.getMembers().iterator();
        while (iterator.hasNext()) {
            ProjectMember existingMember = iterator.next();
            Long devId = existingMember.getDeveloper().getDeveloperId();
            if (desiredRoles.containsKey(devId)) {
                existingMember.setRole(desiredRoles.get(devId));
                existingByDevId.put(devId, existingMember);
            } else {
                iterator.remove();
            }
        }

        // Add newly added members
        for (Map.Entry<Long, ProjectMemberRole> entry : desiredRoles.entrySet()) {
            if (!existingByDevId.containsKey(entry.getKey())) {
                Developer memberDev = entry.getKey().equals(owner.getDeveloperId())
                        ? owner
                        : findDeveloperOrThrow(entry.getKey());
                project.getMembers().add(new ProjectMember(memberDev, project, entry.getValue()));
            }
        }
    }

    private void ensureOwnerMembership(Project project, Developer owner) {
        for (ProjectMember member : project.getMembers()) {
            if (member.getDeveloper().getDeveloperId().equals(owner.getDeveloperId())) {
                member.setRole(ProjectMemberRole.OWNER);
                return;
            }
        }
        project.getMembers().add(new ProjectMember(owner, project, ProjectMemberRole.OWNER));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
