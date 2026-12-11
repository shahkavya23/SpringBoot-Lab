package com.devconnect.DevConnect.repository;
import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
public interface DeveloperRepository extends JpaRepository<Developer, Long> {
    boolean existsByEmailIgnoreCaseOrPhoneNumber(String email, String phoneNumber);
    @Query("select count(d) from Developer d where d.developerId <> :id and (lower(d.email) = lower(:email) or d.phoneNumber = :phone)")
    long countConflicts(@Param("id") Long id, @Param("email") String email, @Param("phone") String phone);
    @Query("select distinct d from Developer d join d.skills s where lower(s.name) = lower(:skill)")
    List<Developer> getDeveloperBySkill(@Param("skill") String skill);
}
