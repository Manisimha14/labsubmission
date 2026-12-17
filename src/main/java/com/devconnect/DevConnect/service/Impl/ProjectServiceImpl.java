package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import com.devconnect.DevConnect.service.SkillResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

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
        return projectRepository.findAllByOrderByProjectTitleAsc().stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long id) {
        return ProjectResponseDTO.from(findProject(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new BadRequestException("The skill query parameter is required.");
        }
        return projectRepository.findByTechStackSkill(skill.trim()).stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long id) {
        if (!developerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Developer", "id", id);
        }
        return projectRepository.findAllByDeveloperId(id).stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO request) {
        validateProjectFields(request.getProjectTitle(), request.getDescription(), request.getOwnerId());
        Project project = new Project();
        project.setProjectTitle(request.getProjectTitle().trim());
        project.setDescription(request.getDescription().trim());
        project.setOwner(findDeveloper(request.getOwnerId()));
        project.setTechStack(skillResolver.resolve(request.getTechStack()));
        project.setGithubUrl(request.getGithubUrl());
        project.addMember(new ProjectMember(project.getOwner(), project, ProjectMemberRole.OWNER));
        return ProjectResponseDTO.from(projectRepository.save(project));
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO request) {
        validateProjectFields(request.getProjectTitle(), request.getDescription(), request.getOwnerId());
        Project project = findProject(id);
        Developer newOwner = findDeveloper(request.getOwnerId());
        project.setProjectTitle(request.getProjectTitle().trim());
        project.setDescription(request.getDescription().trim());
        project.setTechStack(skillResolver.resolve(request.getTechStack()));
        project.setGithubUrl(request.getGithubUrl());
        updateOwnerMembership(project, newOwner);
        project.setOwner(newOwner);
        return ProjectResponseDTO.from(projectRepository.save(project));
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO request) {
        if (!request.getUnknownFields().isEmpty()) {
            throw new BadRequestException("Unsupported fields: "
                    + String.join(", ", request.getUnknownFields().keySet()));
        }
        Project project = findProject(id);

        if (request.getProjectTitle() != null) {
            project.setProjectTitle(requiredText(request.getProjectTitle(), "projectTitle"));
        }
        if (request.getDescription() != null) {
            project.setDescription(requiredText(request.getDescription(), "description"));
        }
        if (request.getOwnerId() != null) {
            Developer newOwner = requiredOwner(request.getOwnerId());
            updateOwnerMembership(project, newOwner);
            project.setOwner(newOwner);
        }
        if (request.getTechStack() != null) {
            project.setTechStack(skillResolver.resolve(skillNames(request.getTechStack())));
        }
        if (request.getGithubUrl() != null) {
            project.setGithubUrl(nullableText(request.getGithubUrl(), "githubUrl"));
        }
        return ProjectResponseDTO.from(projectRepository.save(project));
    }

    private Project findProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
    }

    private Developer findDeveloper(Long id) {
        return developerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", id));
    }

    private Developer requiredOwner(JsonNode node) {
        if (node.isNull() || !node.canConvertToLong() || node.longValue() <= 0) {
            throw new BadRequestException("ownerId must be a positive integer and cannot be null.");
        }
        return findDeveloper(node.longValue());
    }

    private void updateOwnerMembership(Project project, Developer newOwner) {
        Long previousOwnerId = project.getOwner().getDeveloperId();
        Long newOwnerId = newOwner.getDeveloperId();
        if (previousOwnerId.equals(newOwnerId)) {
            ensureOwnerMember(project, newOwner);
            return;
        }

        for (ProjectMember member : project.getMembers()) {
            if (member.getDeveloper().getDeveloperId().equals(previousOwnerId)
                    && member.getRole() == ProjectMemberRole.OWNER) {
                member.setRole(ProjectMemberRole.CONTRIBUTOR);
            }
        }
        ensureOwnerMember(project, newOwner);
    }

    private void ensureOwnerMember(Project project, Developer owner) {
        for (ProjectMember member : project.getMembers()) {
            if (member.getDeveloper().getDeveloperId().equals(owner.getDeveloperId())) {
                member.setRole(ProjectMemberRole.OWNER);
                return;
            }
        }
        project.addMember(new ProjectMember(owner, project, ProjectMemberRole.OWNER));
    }

    private void validateProjectFields(String title, String description, Long ownerId) {
        requireText(title, "projectTitle");
        requireText(description, "description");
        if (ownerId == null || ownerId <= 0) {
            throw new BadRequestException("ownerId is required and must be a positive integer.");
        }
    }

    private String requiredText(JsonNode node, String field) {
        if (node.isNull() || !node.isTextual() || node.asText().isBlank()) {
            throw new BadRequestException(field + " must be a non-empty string and cannot be null.");
        }
        return node.asText().trim();
    }

    private String nullableText(JsonNode node, String field) {
        if (node.isNull()) {
            return null;
        }
        if (!node.isTextual()) {
            throw new BadRequestException(field + " must be a string or null.");
        }
        return node.asText().trim();
    }

    private List<String> skillNames(JsonNode node) {
        if (node.isNull() || !node.isArray()) {
            throw new BadRequestException("techStack must be an array of skill names; use [] to clear it.");
        }
        List<String> names = new ArrayList<>();
        for (JsonNode value : node) {
            if (!value.isTextual()) {
                throw new BadRequestException("techStack must contain only strings.");
            }
            names.add(value.asText());
        }
        return names;
    }

    private String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(field + " is required and cannot be blank.");
        }
        return value;
    }
}
