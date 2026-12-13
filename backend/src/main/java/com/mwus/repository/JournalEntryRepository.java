package com.mwus.repository;

import com.mwus.entity.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data generates the SQL from these method names (parameterised, so safe from SQL injection). */
public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {
    List<JournalEntry> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<JournalEntry> findByIdAndUserId(Long id, Long userId);
}
