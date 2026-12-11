package com.devconnect.DevConnect.dto.project;

import java.util.List;

public record PatchProjectRequestDTO(String projectTitle, String description, Long ownerId, String githubUrl,
        List<Long> techStackIds, List<ProjectMemberRequestDTO> members) {}
