package com.devconnect.DevConnect.dto.project;

import java.util.List;

public record ProjectMemberRequestDTO(Long developerId, com.devconnect.DevConnect.model.ProjectMemberRole role) {}
