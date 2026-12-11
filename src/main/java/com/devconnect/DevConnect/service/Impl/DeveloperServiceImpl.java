package com.devconnect.DevConnect.service.Impl;
import com.devconnect.DevConnect.dto.developer.*;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.*;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Locale;
import static com.devconnect.DevConnect.service.Impl.RequestSupport.*;

@Service
@Transactional(readOnly = true)
public class DeveloperServiceImpl implements DeveloperService {
    private final DeveloperRepository developers;
    private final SkillRepository skills;
    private final ApiMapper mapper;
    public DeveloperServiceImpl(DeveloperRepository developers, SkillRepository skills, ApiMapper mapper) {
        this.developers = developers; this.skills = skills; this.mapper = mapper;
    }
    private Developer find(Long id) {
        return developers.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer not found"));
    }
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developers.findAll().stream().map(mapper::developer).toList();
    }
    public DeveloperResponseDTO getDeveloperById(Long id) { return mapper.developer(find(id)); }
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        text(skill, "skill", 100);
        return developers.getDeveloperBySkill(skill.trim()).stream().map(mapper::developer).toList();
    }
    @Transactional
    public DeveloperResponseDTO createDeveloper(DeveloperRequestDTO r) {
        var d = new Developer();
        apply(d, r);
        return mapper.developer(developers.saveAndFlush(d));
    }
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long id, DeveloperRequestDTO r) {
        var d = find(id); apply(d, r);
        return mapper.developer(developers.saveAndFlush(d));
    }
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long id, PatchDeveloperRequestDTO r) {
        var d = find(id);
        // Explicit null has the same meaning as omission: leave the field unchanged.
        var merged = new DeveloperRequestDTO(
                r.name() == null ? d.getName() : r.name(),
                r.email() == null ? d.getEmail() : r.email(),
                r.phoneNumber() == null ? d.getPhoneNumber() : r.phoneNumber(),
                r.bio() == null ? d.getBio() : r.bio(),
                r.githubUrl() == null ? d.getGitHubURL() : r.githubUrl(),
                r.linkedInUrl() == null ? d.getLinkedInURL() : r.linkedInUrl(),
                r.yearsOfExperience() == null ? d.getYearsOfExperience() : r.yearsOfExperience(),
                r.skillIds() == null ? d.getSkills().stream().map(s -> s.getId()).toList() : r.skillIds());
        apply(d, merged);
        return mapper.developer(developers.saveAndFlush(d));
    }
    private void apply(Developer d, DeveloperRequestDTO r) {
        text(r.name(), "name", 100); text(r.email(), "email", 255);
        text(r.phoneNumber(), "phoneNumber", 16); text(r.bio(), "bio", 2000);
        require(r.yearsOfExperience() != null && Double.isFinite(r.yearsOfExperience())
                && r.yearsOfExperience() >= 0 && r.yearsOfExperience() <= 60,
                "yearsOfExperience must be between 0 and 60");
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        String phone = r.phoneNumber().trim();
        boolean conflict = d.getDeveloperId() == null
                ? developers.existsByEmailIgnoreCaseOrPhoneNumber(email, phone)
                : developers.countConflicts(d.getDeveloperId(), email, phone) > 0;
        if (conflict) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email or phone already registered");
        d.setName(r.name()); d.setEmail(email); d.setPhoneNumber(phone); d.setBio(r.bio());
        d.setGitHubURL(r.githubUrl()); d.setLinkedInURL(r.linkedInUrl());
        d.setYearsOfExperience(r.yearsOfExperience());
        d.setSkills(skills(r.skillIds(), skills));
    }
}
