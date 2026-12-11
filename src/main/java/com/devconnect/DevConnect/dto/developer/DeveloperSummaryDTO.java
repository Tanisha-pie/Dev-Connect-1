package com.devconnect.DevConnect.dto.developer;

import com.devconnect.DevConnect.model.Developer;

/**
 * Bounded summary DTO representing a Developer inside Project responses without nested entity graphs.
 */
public class DeveloperSummaryDTO {

    private Long id;
    private String name;
    private String email;
    private String githubUrl;

    public DeveloperSummaryDTO() {}

    public static DeveloperSummaryDTO from(Developer developer) {
        if (developer == null) {
            return null;
        }
        DeveloperSummaryDTO summary = new DeveloperSummaryDTO();
        summary.id = developer.getDeveloperId();
        summary.name = developer.getName();
        summary.email = developer.getEmail();
        summary.githubUrl = developer.getGitHubURL();
        return summary;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }
}
