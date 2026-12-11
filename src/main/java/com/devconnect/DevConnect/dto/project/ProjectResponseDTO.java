package com.devconnect.DevConnect.dto.project;

import java.util.List;

public record ProjectResponseDTO(Long id, String projectTitle, String description, Long ownerId, String githubUrl,
        List<SkillSummaryDTO> techStack, List<ProjectMemberResponseDTO> members, java.time.LocalDateTime createdAt) {}
