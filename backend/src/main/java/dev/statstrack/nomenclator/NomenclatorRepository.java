package dev.statstrack.nomenclator;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NomenclatorRepository extends JpaRepository<Nomenclator, Long> {
    List<Nomenclator> findAllByOrderByCode();
    boolean existsByCode(String code);
}
