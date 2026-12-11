package com.devconnect.DevConnect;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import java.util.List;

@Configuration
@Profile("local")
public class LocalSkillCatalog {
    @Bean
    CommandLineRunner seedSkills(SkillRepository skills) {
        return args -> {
            if (skills.count() == 0) {
                skills.saveAll(List.of(new Skill("Java", "Language"),
                        new Skill("Spring Boot", "Framework"), new Skill("PostgreSQL", "Database")));
            }
        };
    }
}
