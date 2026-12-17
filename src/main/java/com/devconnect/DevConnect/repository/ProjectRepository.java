package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findAllByOrderByProjectTitleAsc();

    @Query("""
            SELECT DISTINCT p
            FROM Project p
            JOIN p.techStack s
            WHERE LOWER(s.name) = LOWER(:skillName)
            ORDER BY p.projectTitle
            """)
    List<Project> findByTechStackSkill(@Param("skillName") String skillName);

    @Query("""
            SELECT DISTINCT p
            FROM Project p
            LEFT JOIN p.members m
            WHERE p.owner.developerId = :developerId
               OR m.developer.developerId = :developerId
            ORDER BY p.projectTitle
            """)
    List<Project> findAllByDeveloperId(@Param("developerId") Long developerId);
}
