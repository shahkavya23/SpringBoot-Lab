package com.devconnect.DevConnect.service;
import com.devconnect.DevConnect.dto.developer.*;
import java.util.List;
public interface DeveloperService {
    List<DeveloperResponseDTO> getAllDevelopers();
    DeveloperResponseDTO getDeveloperById(Long id);
    List<DeveloperResponseDTO> getDevelopersBySkill(String skill);
    DeveloperResponseDTO createDeveloper(DeveloperRequestDTO request);
    DeveloperResponseDTO replaceDeveloper(Long id, DeveloperRequestDTO request);
    DeveloperResponseDTO updateDeveloper(Long id, PatchDeveloperRequestDTO request);
}
