package com.devconnect.DevConnect.controller;
import com.devconnect.DevConnect.dto.developer.*;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/developers")
public class DeveloperController {
    private final DeveloperService service;
    public DeveloperController(DeveloperService service) { this.service = service; }

    @GetMapping
    public List<DeveloperResponseDTO> getAll() { return service.getAllDevelopers(); }

    @GetMapping("/{id}")
    public DeveloperResponseDTO getById(@PathVariable Long id) { return service.getDeveloperById(id); }

    @GetMapping("/search")
    public List<DeveloperResponseDTO> search(@RequestParam String skill) {
        return service.getDevelopersBySkill(skill);
    }

    @PostMapping
    public ResponseEntity<DeveloperResponseDTO> create(@RequestBody DeveloperRequestDTO request) {
        var response = service.createDeveloper(request);
        return ResponseEntity.created(URI.create("/api/v1/developers/" + response.id())).body(response);
    }

    @PutMapping("/{id}")
    public DeveloperResponseDTO replace(@PathVariable Long id, @RequestBody DeveloperRequestDTO request) {
        return service.replaceDeveloper(id, request);
    }

    @PatchMapping("/{id}")
    public DeveloperResponseDTO patch(@PathVariable Long id, @RequestBody PatchDeveloperRequestDTO request) {
        return service.updateDeveloper(id, request);
    }
}
