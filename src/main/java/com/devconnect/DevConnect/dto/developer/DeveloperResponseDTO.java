package com.devconnect.DevConnect.dto.developer;
import com.devconnect.DevConnect.dto.project.SkillSummaryDTO;
import java.time.LocalDateTime;
import java.util.List;
public record DeveloperResponseDTO(Long id, String name, String email, String phoneNumber,
        String bio, Double yearsOfExperience, String githubUrl, String linkedInUrl,
        List<SkillSummaryDTO> skills, long activeProjectCount,
        LocalDateTime createdAt, LocalDateTime updatedAt) {}
