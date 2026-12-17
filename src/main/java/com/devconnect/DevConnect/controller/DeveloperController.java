package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.service.DeveloperService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

@RequestMapping("/api/v1/developers")
@RestController
@Tag(name = "Developer API", description = "Create, retrieve, update, and search developers.")
public class DeveloperController {

    private final DeveloperService developerService;

    public DeveloperController(DeveloperService developerService) {
        this.developerService = developerService;
    }

    @GetMapping
    @Operation(summary = "List developers", description = "Returns all developers as response DTOs; an empty collection returns 200 with [].")
    @ApiResponse(responseCode = "200", description = "Developer list",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = DeveloperResponseDTO.class))))
    public ResponseEntity<List<DeveloperResponseDTO>> getDevelopers() {
        return ResponseEntity.ok(developerService.getAllDevelopers());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get developer by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Developer found",
                    content = @Content(schema = @Schema(implementation = DeveloperResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Developer does not exist",
                    content = @Content(schema = @Schema(implementation = com.devconnect.DevConnect.dto.ErrorResponseDTO.class)))
    })
    public ResponseEntity<DeveloperResponseDTO> getDeveloperById(
            @Parameter(description = "Developer ID", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(developerService.getDeveloperById(id));
    }

    @GetMapping("/search")
    @Operation(summary = "Search developers by skill", description = "Matches skill names case-insensitively. Optional name filters by substring; count is capped at 1000.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Matching developers, possibly an empty list",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = DeveloperResponseDTO.class)))),
            @ApiResponse(responseCode = "400", description = "Invalid query parameter")
    })
    public ResponseEntity<List<DeveloperResponseDTO>> getDeveloperBySkill(
            @Parameter(description = "Skill name", example = "Java") @RequestParam String skill,
            @Parameter(description = "Optional name substring") @RequestParam(required = false) String name,
            @Parameter(description = "Maximum results from 1 to 1000") @RequestParam(defaultValue = "10") int count) {
        return ResponseEntity.ok(developerService.getDevelopersBySkill(skill, name, count));
    }

    @PostMapping
    @Operation(summary = "Create developer", description = "Creates a developer. Skills are supplied by name; unknown names are created in the General category.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Developer created",
                    content = @Content(schema = @Schema(implementation = DeveloperResponseDTO.class),
                            examples = @ExampleObject(value = "{\"id\":1,\"name\":\"Alex Rivera\",\"email\":\"alex@example.test\",\"phoneNumber\":\"+15555550123\",\"skills\":[\"Java\"]}"))),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "409", description = "Email or phone number already exists")
    })
    public ResponseEntity<DeveloperResponseDTO> createDeveloper(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(schema = @Schema(implementation = CreateDeveloperRequestDTO.class),
                            examples = @ExampleObject(value = "{\"name\":\"Alex Rivera\",\"email\":\"alex@example.test\",\"phoneNumber\":\"+15555550123\",\"bio\":\"Backend engineer\",\"yearsOfExperience\":5,\"skills\":[\"Java\",\"Spring\"],\"githubUrl\":\"https://github.com/alex\"}")))
            @Valid @RequestBody CreateDeveloperRequestDTO request) {
        return ResponseEntity.status(201).body(developerService.createDeveloper(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace developer", description = "Replaces all client-managed fields. Omitted nullable values are cleared; ID and timestamps remain server-managed.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Developer replaced",
                    content = @Content(schema = @Schema(implementation = DeveloperResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Required field or value is invalid"),
            @ApiResponse(responseCode = "404", description = "Developer does not exist"),
            @ApiResponse(responseCode = "409", description = "Email or phone number already exists")
    })
    public ResponseEntity<DeveloperResponseDTO> replaceDeveloper(
            @Parameter(description = "Developer ID", example = "1") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = UpdateDeveloperRequestDTO.class),
                            examples = @ExampleObject(value = "{\"name\":\"Alex Rivera\",\"email\":\"alex@example.test\",\"phoneNumber\":\"+15555550123\",\"bio\":\"Senior backend engineer\",\"yearsOfExperience\":6,\"skills\":[\"Java\",\"Spring Boot\"],\"githubUrl\":null,\"linkedInUrl\":null}")))
            @RequestBody UpdateDeveloperRequestDTO request) {
        return ResponseEntity.ok(developerService.replaceDeveloper(id, request));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Partially update developer", description = "Only supplied fields change. Omitted fields are unchanged. Explicit null clears githubUrl, linkedInUrl, or yearsOfExperience; null for required fields or skills is rejected. Use skills:[] to clear skills.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Developer updated",
                    content = @Content(schema = @Schema(implementation = DeveloperResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Invalid field, explicit null, or unsupported property"),
            @ApiResponse(responseCode = "404", description = "Developer does not exist"),
            @ApiResponse(responseCode = "409", description = "Email or phone number already exists")
    })
    public ResponseEntity<DeveloperResponseDTO> updateDeveloper(
            @Parameter(description = "Developer ID", example = "1") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(schema = @Schema(implementation = PatchDeveloperRequestDTO.class),
                            examples = @ExampleObject(value = "{\"bio\":\"Updated bio\",\"githubUrl\":null}")))
            @RequestBody PatchDeveloperRequestDTO request) {
        return ResponseEntity.ok(developerService.updateDeveloper(id, request));
    }
}
