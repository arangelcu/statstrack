package dev.statstrack.model;

import dev.statstrack.model.Enums.*;
import dev.statstrack.model.Repos.*;
import dev.statstrack.nomenclator.Nomenclator;
import dev.statstrack.nomenclator.NomenclatorItem;
import dev.statstrack.nomenclator.NomenclatorItemRepository;
import dev.statstrack.nomenclator.NomenclatorRepository;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Designs statistical models: versioned row (indicator) / column (category) structure. */
@Service
public class ModelService {
    public record RowSpec(String code, String name, String unit, String parentCode, Aggregation aggregation) {}
    public record ColumnSpec(String code, String name, String formula, String accumulateOf, String accumulateScope, String dataType) {}
    public record Structure(ModelVersion version, List<ModelRow> rows, List<ModelColumn> columns) {}

    private final Models models; private final Versions versions; private final Rows rows; private final Columns columns;
    private final NomenclatorRepository nomenclators; private final NomenclatorItemRepository nomenclatorItems;

    public ModelService(Models models, Versions versions, Rows rows, Columns columns,
                        NomenclatorRepository nomenclators, NomenclatorItemRepository nomenclatorItems) {
        this.models = models; this.versions = versions; this.rows = rows; this.columns = columns;
        this.nomenclators = nomenclators; this.nomenclatorItems = nomenclatorItems;
    }

    public StatModel model(Long id) {
        return models.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public ModelVersion structureVersion(Long versionId) {
        return versions.findById(versionId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public Structure structure(ModelVersion v) {
        return new Structure(v, rows.findByVersionIdOrderBySortOrder(v.getId()), columns.findByVersionIdOrderBySortOrder(v.getId()));
    }

    /** The version shown in the designer: the open draft if any, else the latest published. */
    public Optional<ModelVersion> latest(Long modelId) {
        return versions.findByModelIdOrderByNumberDesc(modelId).stream().findFirst();
    }

    public Optional<ModelVersion> published(Long modelId) {
        return versions.findFirstByModelIdAndStatusOrderByNumberDesc(modelId, VersionStatus.PUBLISHED);
    }

    /** Replaces the draft structure; starts a new draft version if the latest one is already published. */
    @Transactional
    public Structure saveStructure(Long modelId, List<RowSpec> rowSpecs, List<ColumnSpec> colSpecs) {
        StatModel model = model(modelId);
        validate(rowSpecs, colSpecs);
        if (model.getShape() == Shape.RECORDS && !rowSpecs.isEmpty()) throw bad("records.noRows");
        if (model.getShape() == Shape.RECORDS && colSpecs.stream().anyMatch(c -> (c.formula() != null && !c.formula().isBlank()) || (c.accumulateOf() != null && !c.accumulateOf().isBlank()))) throw bad("records.noFormulas");
        ModelVersion draft = latest(modelId).filter(v -> v.getStatus() == VersionStatus.DRAFT).orElseGet(() -> {
            int next = latest(modelId).map(v -> v.getNumber() + 1).orElse(1);
            return versions.save(new ModelVersion(modelId, next));
        });
        rows.clearParents(draft.getId());
        rows.deleteByVersionId(draft.getId());
        columns.deleteByVersionId(draft.getId());
        rows.flush();
        Map<String, Long> ids = new HashMap<>();
        int order = 0;
        // parents must be inserted before children: iterate until every row is placed
        List<RowSpec> pending = new ArrayList<>(rowSpecs);
        while (!pending.isEmpty()) {
            int before = pending.size();
            for (Iterator<RowSpec> it = pending.iterator(); it.hasNext();) {
                RowSpec s = it.next();
                if (s.parentCode() != null && !ids.containsKey(s.parentCode())) continue;
                ModelRow r = new ModelRow();
                r.setVersionId(draft.getId()); r.setCode(s.code()); r.setName(s.name()); r.setUnit(s.unit());
                r.setParentId(s.parentCode() == null ? null : ids.get(s.parentCode()));
                r.setSortOrder(order++);
                r.setAggregation(s.aggregation() == null ? Aggregation.SUM : s.aggregation());
                ids.put(s.code(), rows.save(r).getId());
                it.remove();
            }
            if (pending.size() == before) throw bad("row.parent.invalid");
        }
        order = 0;
        for (ColumnSpec c : colSpecs) {
            ModelColumn mc = new ModelColumn();
            mc.setVersionId(draft.getId()); mc.setCode(c.code()); mc.setName(c.name());
            mc.setFormula(c.formula() == null || c.formula().isBlank() ? null : c.formula());
            if (c.accumulateOf() != null && !c.accumulateOf().isBlank()) {
                mc.setAccumulateOf(c.accumulateOf());
                mc.setAccumulateScope(java.util.Set.of("ALL", "PREV_YEAR").contains(c.accumulateScope()) ? c.accumulateScope() : "YEAR");
            }
            mc.setDataType(c.dataType() != null && java.util.Set.of("TEXT", "DATE").contains(c.dataType()) ? c.dataType() : "NUMBER");
            mc.setSortOrder(order++);
            columns.save(mc);
        }
        return structure(draft);
    }

    /**
     * Rebuilds the draft's indicator rows from the active items of a nomenclator (a tree keeps its hierarchy),
     * leaving the columns as they are. Rows stay linked to their nomenclator items.
     */
    @Transactional
    public Structure importRowsFromNomenclator(Long modelId, Long nomenclatorId, Aggregation aggregation, String unit) {
        StatModel m = model(modelId);
        if (m.getShape() == Shape.RECORDS) throw bad("records.noRows");
        Nomenclator nom = nomenclators.findById(nomenclatorId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "nomenclator.notFound"));
        List<NomenclatorItem> items = nomenclatorItems.findByNomenclatorIdOrderBySortOrderAscCodeAsc(nom.getId()).stream()
            .filter(NomenclatorItem::isActive).sorted(Comparator.comparing(NomenclatorItem::getPath)).toList();
        if (items.isEmpty()) throw bad("nomenclator.empty");
        Map<Long, String> codeById = items.stream().collect(Collectors.toMap(NomenclatorItem::getId, NomenclatorItem::getCode));
        List<RowSpec> specs = items.stream().map(i -> new RowSpec(i.getCode(), i.getName(), unit == null || unit.isBlank() ? null : unit,
            i.getParentId() == null ? null : codeById.get(i.getParentId()), aggregation == null ? Aggregation.SUM : aggregation)).toList();
        List<ColumnSpec> cols = latest(modelId).map(v -> columns.findByVersionIdOrderBySortOrder(v.getId()).stream()
            .map(c -> new ColumnSpec(c.getCode(), c.getName(), c.getFormula(), c.getAccumulateOf(), c.getAccumulateScope(), c.getDataType())).toList())
            .orElse(List.of());
        Structure st = saveStructure(modelId, specs, cols);
        Map<String, Long> itemByCode = items.stream().collect(Collectors.toMap(NomenclatorItem::getCode, NomenclatorItem::getId));
        st.rows().forEach(r -> r.setNomenclatorItemId(itemByCode.get(r.getCode())));
        return st;
    }

    @Transactional
    public ModelVersion publish(Long modelId) {
        ModelVersion v = latest(modelId).filter(x -> x.getStatus() == VersionStatus.DRAFT)
            .orElseThrow(() -> bad("version.noDraft"));
        Structure s = structure(v);
        boolean records = model(modelId).getShape() == Shape.RECORDS;
        if ((!records && s.rows().isEmpty()) || s.columns().isEmpty()) throw bad("version.empty");
        v.setStatus(VersionStatus.PUBLISHED);
        v.setPublishedAt(LocalDateTime.now());
        return v;
    }

    private void validate(List<RowSpec> rs, List<ColumnSpec> cs) {
        if (rs.stream().map(RowSpec::code).distinct().count() != rs.size()) throw bad("row.code.duplicate");
        if (cs.stream().map(ColumnSpec::code).distinct().count() != cs.size()) throw bad("column.code.duplicate");
        Set<String> codes = cs.stream().map(ColumnSpec::code).collect(Collectors.toSet());
        for (ColumnSpec c : cs) {
            boolean acc = c.accumulateOf() != null && !c.accumulateOf().isBlank();
            if (acc) {
                if (c.formula() != null && !c.formula().isBlank()) throw bad("column.formulaAndAccumulate");
                if (!codes.contains(c.accumulateOf()) || c.accumulateOf().equals(c.code())) throw bad("column.accumulate.invalid");
                boolean srcIsAcc = cs.stream().anyMatch(x -> x.code().equals(c.accumulateOf()) && x.accumulateOf() != null && !x.accumulateOf().isBlank());
                if (srcIsAcc) throw bad("column.accumulate.invalid");
                continue;
            }
            if (c.formula() == null || c.formula().isBlank()) continue;
            try { FormulaEvaluator.validate(c.formula(), codes); }
            catch (IllegalArgumentException e) { throw bad("formula.invalid: " + e.getMessage()); }
        }
    }

    private static ResponseStatusException bad(String key) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, key); }
}
