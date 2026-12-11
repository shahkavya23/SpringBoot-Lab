package com.devconnect.DevConnect.service.Impl;
import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.model.*;
import com.devconnect.DevConnect.repository.*;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static com.devconnect.DevConnect.service.Impl.RequestSupport.*;

@Service
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {
    private final ProjectRepository projects;
    private final DeveloperRepository developers;
    private final SkillRepository skills;
    private final ApiMapper mapper;
    public ProjectServiceImpl(ProjectRepository projects, DeveloperRepository developers,
                              SkillRepository skills, ApiMapper mapper) {
        this.projects = projects; this.developers = developers; this.skills = skills; this.mapper = mapper;
    }
    private Project find(Long id) {
        return projects.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
    }
    private Developer developer(Long id) {
        require(id != null && id > 0, "developer ID is required and must be positive");
        return developers.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer not found"));
    }
    public List<ProjectResponseDTO> getAllProjects() {
        return projects.findAll().stream().map(mapper::project).toList();
    }
    public ProjectResponseDTO getProjectById(Long id) { return mapper.project(find(id)); }
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        text(skill, "skill", 100);
        return projects.findBySkill(skill.trim()).stream().map(mapper::project).toList();
    }
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long id) {
        developer(id);
        return projects.findByDeveloperId(id).stream().map(mapper::project).toList();
    }
    @Transactional
    public ProjectResponseDTO createProject(ProjectRequestDTO r) {
        var p = new Project(); apply(p, r);
        return mapper.project(projects.saveAndFlush(p));
    }
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, ProjectRequestDTO r) {
        var p = find(id); apply(p, r);
        return mapper.project(projects.saveAndFlush(p));
    }
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO r) {
        var p = find(id);
        apply(p, new ProjectRequestDTO(
                r.projectTitle() == null ? p.getProjectTitle() : r.projectTitle(),
                r.description() == null ? p.getDescription() : r.description(),
                r.ownerId() == null ? p.getOwner().getDeveloperId() : r.ownerId(),
                r.githubUrl() == null ? p.getGithubUrl() : r.githubUrl(),
                r.techStackIds() == null ? p.getTechStack().stream().map(s -> s.getId()).toList() : r.techStackIds(),
                r.members() == null ? p.getMembers().stream().map(m -> new ProjectMemberRequestDTO(
                        m.getDeveloper().getDeveloperId(), m.getRole())).toList() : r.members()));
        return mapper.project(projects.saveAndFlush(p));
    }
    private void apply(Project p, ProjectRequestDTO r) {
        text(r.projectTitle(), "projectTitle", 255); text(r.description(), "description", 2000);
        Developer owner = developer(r.ownerId());
        var stack = skills(r.techStackIds(), skills);
        var requested = r.members() == null ? List.<ProjectMemberRequestDTO>of() : r.members();
        var ids = new HashSet<Long>();
        var resolved = new LinkedHashMap<Long, Developer>();
        for (var m : requested) {
            require(m != null && m.developerId() != null && m.role() != null, "Members require developerId and role");
            if (!ids.add(m.developerId()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Duplicate project member");
            require(m.role() != ProjectMemberRole.OWNER || m.developerId().equals(r.ownerId()),
                    "Only the project owner may have the OWNER role");
            resolved.put(m.developerId(), developer(m.developerId()));
        }
        p.setProjectTitle(r.projectTitle()); p.setDescription(r.description());
        p.setOwner(owner); p.setGithubUrl(r.githubUrl()); p.setTechStack(stack);
        // Keep retained membership rows, IDs and joinedAt; remove missing rows via orphanRemoval.
        p.getMembers().removeIf(m -> !ids.contains(m.getDeveloper().getDeveloperId()));
        for (var m : requested) {
            var member = p.getMembers().stream()
                    .filter(existing -> existing.getDeveloper().getDeveloperId().equals(m.developerId()))
                    .findFirst().orElse(null);
            if (member == null) {
                p.getMembers().add(new ProjectMember(resolved.get(m.developerId()), p, m.role()));
            } else {
                member.setRole(m.role());
            }
        }
    }
}
