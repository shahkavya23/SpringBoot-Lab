package com.devconnect.DevConnect.dto.project;

import java.util.List;

public record ProjectMemberResponseDTO(Long developerId, com.devconnect.DevConnect.model.ProjectMemberRole role, java.time.LocalDateTime joinedAt) {}
