package dev.statstrack.organization;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntityTypeRepository extends JpaRepository<EntityType, Long> {
    List<EntityType> findAllByOrderByCode();
    boolean existsByCode(String code);
}
