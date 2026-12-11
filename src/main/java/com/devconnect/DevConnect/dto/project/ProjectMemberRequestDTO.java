package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectMemberRole;
import jakarta.validation.constraints.NotNull;

/**
 * Request item representing a developer membership and role assignment on a Project.
 */
public class ProjectMemberRequestDTO {

    @NotNull(message = "Member developerId is required")
    private Long developerId;

    private ProjectMemberRole role;

    public ProjectMemberRequestDTO() {}

    public ProjectMemberRequestDTO(Long developerId, ProjectMemberRole role) {
        this.developerId = developerId;
        this.role = role;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public ProjectMemberRole getRole() {
        return role;
    }

    public void setRole(ProjectMemberRole role) {
        this.role = role;
    }
}
