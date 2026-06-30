package com.enterprise.pm.core.repository;

import com.enterprise.pm.core.domain.Timesheet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface TimesheetRepository extends JpaRepository<Timesheet, Long> {

    @Query("SELECT t FROM Timesheet t JOIN FETCH t.user WHERE t.task.id = :taskId ORDER BY t.date DESC")
    List<Timesheet> findByTaskIdWithUser(@Param("taskId") Long taskId);

    @Query("SELECT t FROM Timesheet t JOIN FETCH t.task WHERE t.user.id = :userId ORDER BY t.date DESC")
    List<Timesheet> findByUserIdWithTask(@Param("userId") Long userId);

    List<Timesheet> findByUserIdAndDateBetween(Long userId, LocalDate start, LocalDate end);
}
