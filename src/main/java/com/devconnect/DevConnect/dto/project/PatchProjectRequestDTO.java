package com.devconnect.DevConnect.dto.project;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.List;

/**
 * Partial-update request contract for PATCH /api/v1/projects/{id}.
 *
 * Field presence is tracked per property via setter invocation:
 * - Omitted fields (hasXxx == false) remain unchanged.
 * - Explicit null on required fields (projectTitle, description, ownerId) is rejected with 400 Bad Request.
 * - Explicit null on nullable fields (githubUrl, techStack/techStackIds, members) clears or resets them.
 */
public class PatchProjectRequestDTO {

    @Size(min = 2, max = 150, message = "Project title must be between 2 and 150 characters")
    private String projectTitle;
    private boolean hasProjectTitle;

    @Size(max = 3000, message = "Description must not exceed 3000 characters")
    private String description;
    private boolean hasDescription;

    private Long ownerId;
    private boolean hasOwnerId;

    @URL(message = "Please enter a valid URL")
    private String githubUrl;
    private boolean hasGithubUrl;

    private List<Long> techStackIds;
    private boolean hasTechStackIds;

    private List<String> techStack;
    private boolean hasTechStack;

    private List<@Valid ProjectMemberRequestDTO> members;
    private boolean hasMembers;

    public PatchProjectRequestDTO() {}

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
        this.hasProjectTitle = true;
    }

    public boolean hasProjectTitle() {
        return hasProjectTitle;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.hasDescription = true;
    }

    public boolean hasDescription() {
        return hasDescription;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.hasOwnerId = true;
    }

    public boolean hasOwnerId() {
        return hasOwnerId;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
        this.hasGithubUrl = true;
    }

    public boolean hasGithubUrl() {
        return hasGithubUrl;
    }

    public List<Long> getTechStackIds() {
        return techStackIds;
    }

    public void setTechStackIds(List<Long> techStackIds) {
        this.techStackIds = techStackIds;
        this.hasTechStackIds = true;
    }

    public boolean hasTechStackIds() {
        return hasTechStackIds;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.techStack = techStack;
        this.hasTechStack = true;
    }

    public boolean hasTechStack() {
        return hasTechStack;
    }

    public List<ProjectMemberRequestDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequestDTO> members) {
        this.members = members;
        this.hasMembers = true;
    }

    public boolean hasMembers() {
        return hasMembers;
    }
}
