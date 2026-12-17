package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import com.devconnect.DevConnect.service.SkillResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillResolver skillResolver) {
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll().stream()
                .map(DeveloperResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperById(Long developerId) {
        return DeveloperResponseDTO.from(findDeveloper(developerId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill, String name, int count) {
        if (skill == null || skill.isBlank()) {
            throw new BadRequestException("The skill query parameter is required.");
        }
        if (count < 1 || count > 1000) {
            throw new BadRequestException("Count must be between 1 and 1000.");
        }
        String normalizedName = name == null || name.isBlank() ? null : name.trim().toLowerCase(Locale.ROOT);
        return developerRepository.getDeveloperBySkill(skill.trim()).stream()
                .filter(developer -> normalizedName == null
                        || developer.getName().toLowerCase(Locale.ROOT).contains(normalizedName))
                .limit(count)
                .map(DeveloperResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO request) {
        requireText(request.getName(), "name");
        requireText(request.getEmail(), "email");
        requireText(request.getPhoneNumber(), "phoneNumber");
        requireText(request.getBio(), "bio");
        validateYears(request.getYearsOfExperience());
        ensureUnique(request.getEmail(), request.getPhoneNumber(), null);

        Developer developer = new Developer();
        applyDeveloperFields(developer, request.getName(), request.getEmail(), request.getPhoneNumber(),
                request.getBio(), request.getGithubUrl(), request.getLinkedInUrl(),
                request.getYearsOfExperience(), skillResolver.resolve(request.getSkills()));
        return DeveloperResponseDTO.from(developerRepository.save(developer));
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO request) {
        Developer developer = findDeveloper(developerId);
        requireText(request.getName(), "name");
        requireText(request.getEmail(), "email");
        requireText(request.getPhoneNumber(), "phoneNumber");
        requireText(request.getBio(), "bio");
        validateYears(request.getYearsOfExperience());
        ensureUnique(request.getEmail(), request.getPhoneNumber(), developerId);

        applyDeveloperFields(developer, request.getName(), request.getEmail(), request.getPhoneNumber(),
                request.getBio(), request.getGithubUrl(), request.getLinkedInUrl(),
                request.getYearsOfExperience(), skillResolver.resolve(request.getSkills()));
        return DeveloperResponseDTO.from(developerRepository.save(developer));
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO request) {
        if (!request.getUnknownFields().isEmpty()) {
            throw new BadRequestException("Unsupported fields: " + String.join(", ", request.getUnknownFields().keySet()));
        }

        Developer developer = findDeveloper(developerId);
        String name = request.getName() == null ? developer.getName() : requiredText(request.getName(), "name");
        String email = request.getEmail() == null ? developer.getEmail() : requiredText(request.getEmail(), "email");
        String phoneNumber = request.getPhoneNumber() == null
                ? developer.getPhoneNumber()
                : requiredText(request.getPhoneNumber(), "phoneNumber");
        String bio = request.getBio() == null ? developer.getBio() : requiredText(request.getBio(), "bio");
        String githubUrl = request.getGithubUrl() == null
                ? developer.getGitHubURL()
                : nullableText(request.getGithubUrl(), "githubUrl");
        String linkedInUrl = request.getLinkedInUrl() == null
                ? developer.getLinkedInURL()
                : nullableText(request.getLinkedInUrl(), "linkedInUrl");
        Double yearsOfExperience = request.getYearsOfExperience() == null
                ? developer.getYearsOfExperience()
                : nullableNumber(request.getYearsOfExperience(), "yearsOfExperience");
        List<Skill> skills = request.getSkills() == null
                ? developer.getSkills()
                : skillResolver.resolve(skillNames(request.getSkills(), "skills"));

        validateYears(yearsOfExperience);
        ensureUnique(email, phoneNumber, developerId);
        applyDeveloperFields(developer, name, email, phoneNumber, bio, githubUrl, linkedInUrl,
                yearsOfExperience, skills);
        return DeveloperResponseDTO.from(developerRepository.save(developer));
    }

    private Developer findDeveloper(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));
    }

    private void ensureUnique(String email, String phoneNumber, Long excludedId) {
        boolean duplicate = excludedId == null
                ? developerRepository.existsByEmailIgnoreCaseOrPhoneNumber(email, phoneNumber)
                : developerRepository.existsByEmailIgnoreCaseAndDeveloperIdNot(email, excludedId)
                    || developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, excludedId);
        if (duplicate) {
            throw new ConflictException("A developer with this email or phone number already exists.");
        }
    }

    private void applyDeveloperFields(
            Developer developer,
            String name,
            String email,
            String phoneNumber,
            String bio,
            String githubUrl,
            String linkedInUrl,
            Double yearsOfExperience,
            List<Skill> skills) {
        developer.setName(name.trim());
        developer.setEmail(email.trim());
        developer.setPhoneNumber(phoneNumber.trim());
        developer.setBio(bio.trim());
        developer.setGitHubURL(githubUrl);
        developer.setLinkedInURL(linkedInUrl);
        developer.setYearsOfExperience(yearsOfExperience);
        developer.setSkills(skills);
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

    private Double nullableNumber(JsonNode node, String field) {
        if (node.isNull()) {
            return null;
        }
        if (!node.isNumber()) {
            throw new BadRequestException(field + " must be a number or null.");
        }
        return node.doubleValue();
    }

    private List<String> skillNames(JsonNode node, String field) {
        if (node.isNull() || !node.isArray()) {
            throw new BadRequestException(field + " must be an array of skill names; use [] to clear it.");
        }
        List<String> names = new ArrayList<>();
        for (JsonNode value : node) {
            if (!value.isTextual()) {
                throw new BadRequestException(field + " must contain only strings.");
            }
            names.add(value.asText());
        }
        return names;
    }

    private void validateYears(Double yearsOfExperience) {
        if (yearsOfExperience != null && (yearsOfExperience < 0 || yearsOfExperience > 60)) {
            throw new BadRequestException("yearsOfExperience must be between 0 and 60.");
        }
    }

    private String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(field + " is required and cannot be blank.");
        }
        return value;
    }
}
