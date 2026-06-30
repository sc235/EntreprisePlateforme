package com.enterprise.pm.core.repository;

import com.enterprise.pm.core.domain.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    @Query("SELECT p FROM Project p LEFT JOIN FETCH p.manager")
    List<Project> findAllWithManager();

    @Query("SELECT DISTINCT p FROM Project p " +
           "LEFT JOIN FETCH p.manager " +
           "LEFT JOIN p.members m " +
           "WHERE p.manager.id = :userId OR m.user.id = :userId")
    List<Project> findAllByUserIdOrManagerId(@Param("userId") Long userId);
}
