package com.devconnect.DevConnect.dto.developer;

import java.util.List;

public record PatchDeveloperRequestDTO(String name, String email, String phoneNumber, String bio,
        String githubUrl, String linkedInUrl, Double yearsOfExperience, List<Long> skillIds) {}
