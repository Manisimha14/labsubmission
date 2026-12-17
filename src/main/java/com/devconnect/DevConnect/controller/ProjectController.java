package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
@Tag(name = "Project API", description = "Create, retrieve, update, and search projects.")
public class ProjectController {
    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    @Operation(summary = "List projects", description = "Returns all projects as response DTOs; an empty collection returns 200 with [].")
    @ApiResponse(responseCode = "200", description = "Project list",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = ProjectResponseDTO.class))))
    public ResponseEntity<List<ProjectResponseDTO>> getAllProjects() {
        return ResponseEntity.ok(projectService.getAllProjects());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get project by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Project found",
                    content = @Content(schema = @Schema(implementation = ProjectResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Project does not exist",
                    content = @Content(schema = @Schema(implementation = com.devconnect.DevConnect.dto.ErrorResponseDTO.class)))
    })
    public ResponseEntity<ProjectResponseDTO> getProjectById(
            @Parameter(description = "Project ID", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(projectService.getProjectById(id));
    }

    @GetMapping("/search")
    @Operation(summary = "Search projects by skill", description = "Matches technology stack names case-insensitively. An empty result returns 200 with [].")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Matching projects, possibly an empty list",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = ProjectResponseDTO.class)))),
            @ApiResponse(responseCode = "400", description = "Missing or invalid skill query parameter")
    })
    public ResponseEntity<List<ProjectResponseDTO>> getProjectsBySkill(
            @Parameter(description = "Technology/skill name", example = "Java") @RequestParam String skill) {
        return ResponseEntity.ok(projectService.getProjectsBySkill(skill));
    }

    @GetMapping("/developers/{id}")
    @Operation(summary = "Get projects for a developer", description = "Returns owned or enrolled projects, without duplicates.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Projects for the developer, possibly an empty list",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = ProjectResponseDTO.class)))),
            @ApiResponse(responseCode = "404", description = "Developer does not exist")
    })
    public ResponseEntity<List<ProjectResponseDTO>> getProjectsByDeveloperId(
            @Parameter(description = "Developer ID", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(projectService.getProjectsByDeveloperId(id));
    }

    @PostMapping
    @Operation(summary = "Create project", description = "Creates a project owned by an existing developer. The owner is also added as an OWNER member. Skill names are created in the General category if missing.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Project created",
                    content = @Content(schema = @Schema(implementation = ProjectResponseDTO.class),
                            examples = @ExampleObject(value = "{\"id\":1,\"projectTitle\":\"DevConnect API\",\"description\":\"Developer collaboration\",\"ownerId\":1,\"techStack\":[\"Java\"],\"members\":[{\"developerId\":1,\"role\":\"OWNER\"}]}"))),
            @ApiResponse(responseCode = "400", description = "Invalid project fields"),
            @ApiResponse(responseCode = "404", description = "Owner developer does not exist")
    })
    public ResponseEntity<ProjectResponseDTO> createProject(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = CreateProjectRequestDTO.class),
                            examples = @ExampleObject(value = "{\"projectTitle\":\"DevConnect API\",\"description\":\"Developer collaboration\",\"ownerId\":1,\"techStack\":[\"Java\",\"Spring Boot\"],\"githubUrl\":\"https://github.com/example/devconnect\"}")))
            @RequestBody CreateProjectRequestDTO request) {
        return ResponseEntity.status(201).body(projectService.createProject(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace project", description = "Replaces all client-managed fields while preserving the database ID and creation timestamp.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Project replaced",
                    content = @Content(schema = @Schema(implementation = ProjectResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Invalid project fields"),
            @ApiResponse(responseCode = "404", description = "Project or owner developer does not exist")
    })
    public ResponseEntity<ProjectResponseDTO> replaceProject(
            @Parameter(description = "Project ID", example = "1") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = UpdateProjectRequestDTO.class),
                            examples = @ExampleObject(value = "{\"projectTitle\":\"DevConnect API v2\",\"description\":\"Updated collaboration API\",\"ownerId\":1,\"techStack\":[\"Java\",\"PostgreSQL\"],\"githubUrl\":null}")))
            @RequestBody UpdateProjectRequestDTO request) {
        return ResponseEntity.ok(projectService.replaceProject(id, request));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Partially update project", description = "Only supplied fields change. Omitted fields remain unchanged. Explicit null clears nullable githubUrl; null for required fields is rejected. Use techStack:[] to clear technologies.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Project updated",
                    content = @Content(schema = @Schema(implementation = ProjectResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Invalid, null, or unsupported field"),
            @ApiResponse(responseCode = "404", description = "Project or owner developer does not exist")
    })
    public ResponseEntity<ProjectResponseDTO> updateProject(
            @Parameter(description = "Project ID", example = "1") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = PatchProjectRequestDTO.class),
                            examples = @ExampleObject(value = "{\"description\":\"Updated project description\",\"githubUrl\":null}")))
            @RequestBody PatchProjectRequestDTO request) {
        return ResponseEntity.ok(projectService.updateProject(id, request));
    }
}
