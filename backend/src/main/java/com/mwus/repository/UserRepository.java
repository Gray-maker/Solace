package com.mwus.repository;

import com.mwus.entity.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data generates the SQL from these method names (parameterised, so safe from SQL injection). */
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByAnonymousAlias(String alias);
    List<User> findAllByOrderByCreatedAtDesc();
}
