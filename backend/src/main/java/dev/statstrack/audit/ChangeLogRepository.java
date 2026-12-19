package dev.statstrack.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChangeLogRepository extends JpaRepository<ChangeLog, Long> {
    Page<ChangeLog> findAllByOrderByIdDesc(Pageable page);
    Page<ChangeLog> findByUsernameOrderByIdDesc(String username, Pageable page);
}
