package com.mwus.repository;

import com.mwus.entity.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data generates the SQL from these method names (parameterised, so safe from SQL injection). */
public interface ContentReportRepository extends JpaRepository<ContentReport, Long> {
    List<ContentReport> findByStatusOrderByCreatedAtDesc(ReportStatus status);
    List<ContentReport> findAllByOrderByCreatedAtDesc();
    boolean existsByReporterUserIdAndReportedPostId(Long reporterUserId, Long reportedPostId);
}
