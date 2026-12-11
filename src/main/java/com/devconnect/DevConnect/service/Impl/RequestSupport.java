package com.devconnect.DevConnect.service.Impl;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

final class RequestSupport {
    private RequestSupport() {}
    static void require(boolean valid, String message) {
        if (!valid) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
    static void text(String value, String name, int max) {
        require(value != null && !value.isBlank() && value.length() <= max,
                name + " is required and must contain 1-" + max + " characters");
    }
    static List<Skill> skills(List<Long> ids, SkillRepository repository) {
        if (ids == null) return new ArrayList<>();
        require(ids.stream().allMatch(id -> id != null && id > 0), "Skill IDs must be positive");
        var unique = new LinkedHashSet<>(ids);
        var skills = repository.findAllById(unique);
        if (skills.size() != unique.size())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "A skill ID does not exist");
        return new ArrayList<>(skills);
    }
}
