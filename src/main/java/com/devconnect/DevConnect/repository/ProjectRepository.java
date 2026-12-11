package com.devconnect.DevConnect.repository;
import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
public interface ProjectRepository extends JpaRepository<Project, Long> {
    @Query("select distinct p from Project p join p.techStack s where lower(s.name) = lower(:skill)")
    List<Project> findBySkill(@Param("skill") String skill);

    @Query("select distinct p from Project p left join p.members m where p.owner.developerId = :id or m.developer.developerId = :id")
    List<Project> findByDeveloperId(@Param("id") Long id);

    long countByOwner_DeveloperId(Long id);
}
