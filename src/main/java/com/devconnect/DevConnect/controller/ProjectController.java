package com.devconnect.DevConnect.controller;
import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {
    private final ProjectService service;
    public ProjectController(ProjectService service) { this.service = service; }

    @GetMapping
    public List<ProjectResponseDTO> getAll() { return service.getAllProjects(); }

    @GetMapping("/{id}")
    public ProjectResponseDTO getById(@PathVariable Long id) { return service.getProjectById(id); }

    @GetMapping("/search")
    public List<ProjectResponseDTO> search(@RequestParam String skill) {
        return service.getProjectsBySkill(skill);
    }

    @GetMapping("/developers/{id}")
    public List<ProjectResponseDTO> byDeveloper(@PathVariable Long id) {
        return service.getProjectsByDeveloperId(id);
    }

    @PostMapping
    public ResponseEntity<ProjectResponseDTO> create(@RequestBody ProjectRequestDTO request) {
        var response = service.createProject(request);
        return ResponseEntity.created(URI.create("/api/v1/projects/" + response.id())).body(response);
    }

    @PutMapping("/{id}")
    public ProjectResponseDTO replace(@PathVariable Long id, @RequestBody ProjectRequestDTO request) {
        return service.replaceProject(id, request);
    }

    @PatchMapping("/{id}")
    public ProjectResponseDTO patch(@PathVariable Long id, @RequestBody PatchProjectRequestDTO request) {
        return service.updateProject(id, request);
    }
}
