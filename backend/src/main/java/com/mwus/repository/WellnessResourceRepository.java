package com.mwus.repository;

import com.mwus.entity.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data generates the SQL from these method names (parameterised, so safe from SQL injection). */
public interface WellnessResourceRepository extends JpaRepository<WellnessResource, Long> {
    List<WellnessResource> findAllByOrderByCreatedAtDesc();
    List<WellnessResource> findByCategoryOrderByCreatedAtDesc(ResourceCategory category);
}
