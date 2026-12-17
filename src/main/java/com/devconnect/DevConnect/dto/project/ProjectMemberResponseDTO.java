package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectMemberRole;

import java.time.LocalDateTime;

public class ProjectMemberResponseDTO {
    private Long developerId;
    private ProjectMemberRole role;
    private LocalDateTime joinedAt;

    public ProjectMemberResponseDTO() {
    }

    public ProjectMemberResponseDTO(Long developerId, ProjectMemberRole role, LocalDateTime joinedAt) {
        this.developerId = developerId;
        this.role = role;
        this.joinedAt = joinedAt;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public ProjectMemberRole getRole() {
        return role;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
}
