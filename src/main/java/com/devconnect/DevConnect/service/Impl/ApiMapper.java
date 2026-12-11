package com.devconnect.DevConnect.service.Impl;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.model.*;
import com.devconnect.DevConnect.repository.ProjectRepository;
import org.springframework.stereotype.Component;

@Component
public class ApiMapper {
    private final ProjectRepository projects;
    public ApiMapper(ProjectRepository projects) { this.projects = projects; }
    public DeveloperResponseDTO developer(Developer d) {
        return new DeveloperResponseDTO(d.getDeveloperId(), d.getName(), d.getEmail(),
                d.getPhoneNumber(), d.getBio(), d.getYearsOfExperience(), d.getGitHubURL(),
                d.getLinkedInURL(), d.getSkills().stream()
                    .map(s -> new SkillSummaryDTO(s.getId(), s.getName(), s.getCategory())).toList(),
                projects.countByOwner_DeveloperId(d.getDeveloperId()), d.getCreatedAt(), d.getUpdatedAt());
    }
    public ProjectResponseDTO project(Project p) {
        return new ProjectResponseDTO(p.getProjectId(), p.getProjectTitle(), p.getDescription(),
                p.getOwner().getDeveloperId(), p.getGithubUrl(), p.getTechStack().stream()
                    .map(s -> new SkillSummaryDTO(s.getId(), s.getName(), s.getCategory())).toList(),
                p.getMembers().stream().map(m -> new ProjectMemberResponseDTO(
                    m.getDeveloper().getDeveloperId(), m.getRole(), m.getJoinedAt())).toList(), p.getCreatedAt());
    }
}
