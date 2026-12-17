package com.devconnect.DevConnect.dto.developer;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import tools.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.LinkedHashMap;
import java.util.Map;

@Schema(description = "PATCH fields; omitted fields remain unchanged. Explicit null clears nullable fields only.")
public class PatchDeveloperRequestDTO {
    private JsonNode name;
    private JsonNode email;
    private JsonNode phoneNumber;
    private JsonNode bio;
    private JsonNode githubUrl;
    private JsonNode linkedInUrl;
    private JsonNode yearsOfExperience;
    private JsonNode skills;
    private final Map<String, JsonNode> unknownFields = new LinkedHashMap<>();

    @JsonAnySetter
    public void addUnknownField(String field, JsonNode value) {
        unknownFields.put(field, value);
    }

    public Map<String, JsonNode> getUnknownFields() {
        return unknownFields;
    }

    public JsonNode getName() {
        return name;
    }

    @Schema(type = "string", nullable = true)
    public void setName(JsonNode name) {
        this.name = name;
    }

    public JsonNode getEmail() {
        return email;
    }

    @Schema(type = "string", nullable = true)
    public void setEmail(JsonNode email) {
        this.email = email;
    }

    public JsonNode getPhoneNumber() {
        return phoneNumber;
    }

    @Schema(type = "string", nullable = true)
    public void setPhoneNumber(JsonNode phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public JsonNode getBio() {
        return bio;
    }

    @Schema(type = "string", nullable = true)
    public void setBio(JsonNode bio) {
        this.bio = bio;
    }

    public JsonNode getGithubUrl() {
        return githubUrl;
    }

    @Schema(type = "string", nullable = true)
    public void setGithubUrl(JsonNode githubUrl) {
        this.githubUrl = githubUrl;
    }

    public JsonNode getLinkedInUrl() {
        return linkedInUrl;
    }

    @Schema(type = "string", nullable = true)
    public void setLinkedInUrl(JsonNode linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
    }

    public JsonNode getYearsOfExperience() {
        return yearsOfExperience;
    }

    @Schema(type = "number", nullable = true)
    public void setYearsOfExperience(JsonNode yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public JsonNode getSkills() {
        return skills;
    }

    @Schema(type = "array", nullable = true, implementation = String.class)
    public void setSkills(JsonNode skills) {
        this.skills = skills;
    }
}
