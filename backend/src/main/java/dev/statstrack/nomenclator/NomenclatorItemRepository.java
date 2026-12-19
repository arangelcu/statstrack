package dev.statstrack.nomenclator;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NomenclatorItemRepository extends JpaRepository<NomenclatorItem, Long> {
    List<NomenclatorItem> findByNomenclatorIdOrderBySortOrderAscCodeAsc(Long nomenclatorId);
    boolean existsByParentId(Long parentId);
    boolean existsByNomenclatorIdAndCode(Long nomenclatorId, String code);
}
