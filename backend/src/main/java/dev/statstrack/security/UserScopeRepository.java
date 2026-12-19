package dev.statstrack.security;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserScopeRepository extends JpaRepository<UserScope, Long> {
    List<UserScope> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
