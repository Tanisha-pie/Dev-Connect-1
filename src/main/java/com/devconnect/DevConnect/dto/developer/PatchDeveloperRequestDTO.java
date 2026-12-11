package com.devconnect.DevConnect.dto.developer;

import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.util.List;

/**
 * Partial-update request contract for PATCH /api/v1/developers/{id}.
 *
 * Field presence is tracked per property via setter invocation:
 * - Omitted fields (hasXxx == false) remain unchanged.
 * - Explicit null on required fields (name, email, phoneNumber, bio) is rejected with 400 Bad Request.
 * - Explicit null on nullable fields (githubUrl, linkedInUrl, yearsOfExperience, skills/skillIds) clears the field.
 */
public class PatchDeveloperRequestDTO {

    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;
    private boolean hasName;

    @Email(message = "Email must be a valid email address.")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String email;
    private boolean hasEmail;

    @Size(min = 8, max = 16, message = "Phone number must be between 8 and 16 length")
    @Pattern(
            regexp = "^\\+[1-9]\\d{6,14}$",
            message = "Phone number must be in valid E.164 international format (e.g., +919876543210)"
    )
    private String phoneNumber;
    private boolean hasPhoneNumber;

    @Size(max = 2000, message = "Bio must not exceed 2000 characters")
    private String bio;
    private boolean hasBio;

    @URL(message = "Please enter a valid URL")
    private String githubUrl;
    private boolean hasGithubUrl;

    @URL(message = "Please enter a valid URL")
    private String linkedInUrl;
    private boolean hasLinkedInUrl;

    @Min(value = 0, message = "Years of experience cannot be negative")
    @Max(value = 60, message = "Years of experience cannot exceed 60")
    private Double yearsOfExperience;
    private boolean hasYearsOfExperience;

    private List<Long> skillIds;
    private boolean hasSkillIds;

    private List<String> skills;
    private boolean hasSkills;

    public PatchDeveloperRequestDTO() {}

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.hasName = true;
    }

    public boolean hasName() {
        return hasName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.hasEmail = true;
    }

    public boolean hasEmail() {
        return hasEmail;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        this.hasPhoneNumber = true;
    }

    public boolean hasPhoneNumber() {
        return hasPhoneNumber;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
        this.hasBio = true;
    }

    public boolean hasBio() {
        return hasBio;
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

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
        this.hasLinkedInUrl = true;
    }

    public boolean hasLinkedInUrl() {
        return hasLinkedInUrl;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
        this.hasYearsOfExperience = true;
    }

    public boolean hasYearsOfExperience() {
        return hasYearsOfExperience;
    }

    public List<Long> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<Long> skillIds) {
        this.skillIds = skillIds;
        this.hasSkillIds = true;
    }

    public boolean hasSkillIds() {
        return hasSkillIds;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
        this.hasSkills = true;
    }

    public boolean hasSkills() {
        return hasSkills;
    }
}
