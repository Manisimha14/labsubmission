package com.devconnect.DevConnect.dto.project;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import tools.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.LinkedHashMap;
import java.util.Map;

@Schema(description = "PATCH fields; omitted fields remain unchanged. Explicit null clears nullable fields only.")
public class PatchProjectRequestDTO {
    private JsonNode projectTitle;
    private JsonNode description;
    private JsonNode ownerId;
    private JsonNode techStack;
    private JsonNode githubUrl;
    private final Map<String, JsonNode> unknownFields = new LinkedHashMap<>();

    @JsonAnySetter
    public void addUnknownField(String field, JsonNode value) {
        unknownFields.put(field, value);
    }

    public Map<String, JsonNode> getUnknownFields() {
        return unknownFields;
    }

    public JsonNode getProjectTitle() {
        return projectTitle;
    }

    @Schema(type = "string", nullable = true)
    public void setProjectTitle(JsonNode projectTitle) {
        this.projectTitle = projectTitle;
    }

    public JsonNode getDescription() {
        return description;
    }

    @Schema(type = "string", nullable = true)
    public void setDescription(JsonNode description) {
        this.description = description;
    }

    public JsonNode getOwnerId() {
        return ownerId;
    }

    @Schema(type = "integer", format = "int64", nullable = true)
    public void setOwnerId(JsonNode ownerId) {
        this.ownerId = ownerId;
    }

    public JsonNode getTechStack() {
        return techStack;
    }

    @Schema(type = "array", nullable = true, implementation = String.class)
    public void setTechStack(JsonNode techStack) {
        this.techStack = techStack;
    }

    public JsonNode getGithubUrl() {
        return githubUrl;
    }

    @Schema(type = "string", nullable = true)
    public void setGithubUrl(JsonNode githubUrl) {
        this.githubUrl = githubUrl;
    }
}
