package dev.statstrack.organization;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrgEntityRepository extends JpaRepository<OrgEntity, Long> {
    List<OrgEntity> findAllByOrderByPath();
    List<OrgEntity> findByPathStartingWithOrderByPath(String pathPrefix);
    boolean existsByParentId(Long parentId);
    boolean existsByTypeId(Long typeId);
    boolean existsByCode(String code);
}
