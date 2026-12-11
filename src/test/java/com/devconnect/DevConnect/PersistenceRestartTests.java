package com.devconnect.DevConnect;

import com.devconnect.DevConnect.dto.developer.DeveloperRequestDTO;
import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PersistenceRestartTests {
    @TempDir Path directory;
    ConfigurableApplicationContext start() {
        return new SpringApplicationBuilder(DevConnectApplication.class).profiles("test")
                .run("--server.port=0", "--spring.datasource.url=jdbc:h2:file:" +
                        directory.resolve("restart").toAbsolutePath().toString().replace('\\', '/'),
                        "--spring.datasource.username=sa", "--spring.datasource.password=",
                        "--spring.datasource.driver-class-name=org.h2.Driver",
                        "--spring.jpa.hibernate.ddl-auto=update");
    }
    @Test void bothModulesAndRelationshipsSurviveFullApplicationRestart() {
        Long developerId, projectId;
        Object createdAt;
        try (var app = start()) {
            var skill = app.getBean(SkillRepository.class).saveAndFlush(new Skill("Java", "Language"));
            var developer = app.getBean(DeveloperService.class).createDeveloper(new DeveloperRequestDTO(
                    "Restart Test", "restart@example.com", "+919876543210", "Persisted",
                    null, null, 3.0, List.of(skill.getId())));
            developerId = developer.id();
            var project = app.getBean(ProjectService.class).createProject(new ProjectRequestDTO(
                    "Persistent project", "Survives restart", developerId, null,
                    List.of(skill.getId()), List.of(new ProjectMemberRequestDTO(
                    developerId, com.devconnect.DevConnect.model.ProjectMemberRole.OWNER))));
            projectId = project.id(); createdAt = project.createdAt();
        }
        try (var app = start()) {
            var developer = app.getBean(DeveloperService.class).getDeveloperById(developerId);
            var service = app.getBean(ProjectService.class);
            assertEquals("restart@example.com", developer.email());
            assertEquals(1, developer.skills().size());
            var project = service.getProjectById(projectId);
            assertEquals(createdAt, project.createdAt());
            assertEquals(developerId, project.ownerId());
            assertEquals(1, project.members().size());
            assertEquals(1, service.getProjectsByDeveloperId(developerId).size());
            assertEquals(1, service.getProjectsBySkill("JAVA").size());
        }
    }
}
