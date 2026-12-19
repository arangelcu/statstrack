package dev.statstrack.stats;

import dev.statstrack.model.*;
import dev.statstrack.model.Enums.*;
import dev.statstrack.model.Repos.*;
import dev.statstrack.organization.OrgEntity;
import dev.statstrack.organization.OrgEntityRepository;
import dev.statstrack.security.AppUser;
import dev.statstrack.security.AppUserRepository;
import dev.statstrack.security.ScopeRole;
import dev.statstrack.security.UserScope;
import dev.statstrack.security.UserScopeRepository;
import dev.statstrack.security.Role;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Statistical management: filling grids, the review workflow and consolidation up the entity tree. */
@Service
public class StatsService {
    public record RowInfo(Long id, Long parentId, String code, String name, String unit, int level) {}
    public record ColInfo(Long id, String code, String name, String formula, String accumulateOf, String dataType) {}
    public record RecordRow(Long id, Map<String, String> values) {}
    public record RecordInput(Map<String, String> values) {}
    public record Grid(Long modelId, Long periodId, Long entityId, Long submissionId, SubmissionStatus status, String comment,
                       boolean editable, List<RowInfo> rows, List<ColInfo> columns,
                       Map<String, Map<String, BigDecimal>> values, int contributors,
                       String shape, List<RecordRow> records, Map<String, BigDecimal> recordTotals) {}
    public record CellInput(Long rowId, Long columnId, BigDecimal value) {}
    public record InboxItem(Long modelId, String modelCode, String modelName, Long periodId, String periodLabel,
                            Long entityId, String entityName, SubmissionStatus status,
                            java.time.LocalDate endDate, boolean overdue) {}

    private final Models models; private final Periods periods; private final Submissions submissions; private final Cells cells;
    private final Rows rows; private final Columns columns; private final Assignments assignments;
    private final Records records; private final RecordValues recordValues;
    private final OrgEntityRepository entities; private final AppUserRepository users; private final dev.statstrack.audit.AuditService audit; private final UserScopeRepository scopes; private final ModelService modelService;

    public StatsService(Models models, Periods periods, Submissions submissions, Cells cells, Rows rows, Columns columns,
                        Assignments assignments, Records records, RecordValues recordValues, OrgEntityRepository entities, AppUserRepository users, UserScopeRepository scopes, ModelService modelService, dev.statstrack.audit.AuditService audit) {
        this.models = models; this.periods = periods; this.submissions = submissions; this.cells = cells; this.rows = rows;
        this.columns = columns; this.assignments = assignments; this.records = records; this.recordValues = recordValues; this.entities = entities; this.users = users; this.scopes = scopes; this.audit = audit; this.modelService = modelService;
    }

    // ---- access ---------------------------------------------------------------------------------------------

    private AppUser user(Long uid) { return users.findById(uid).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED)); }
    private static boolean isAdmin(AppUser u) { return u.getRole() == Role.ADMIN || u.getRole() == Role.SUPERADMIN; }

    private OrgEntity entity(Long id) { return entities.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "entity.notFound")); }

    /** A scope covers the entity itself and, when flagged, everything below it. */
    private boolean covers(UserScope sc, OrgEntity e) {
        if (sc.getEntityId().equals(e.getId())) return true;
        return sc.isIncludeDescendants() && e.getPath().startsWith(entity(sc.getEntityId()).getPath());
    }
    private boolean anyScope(AppUser u, OrgEntity e, java.util.function.Predicate<UserScope> filter) {
        return scopes.findByUserId(u.getId()).stream().filter(filter).anyMatch(sc -> covers(sc, e));
    }
    private boolean canRead(AppUser u, OrgEntity e) {
        if (isAdmin(u)) return true;
        List<UserScope> mine = scopes.findByUserId(u.getId());
        if (mine.isEmpty()) return u.getRole() == Role.VIEWER; // an unscoped viewer reads the whole tenant
        return mine.stream().anyMatch(sc -> covers(sc, e));
    }
    private boolean canFill(AppUser u, OrgEntity e) {
        if (isAdmin(u)) return true;
        return anyScope(u, e, sc -> sc.getScopeRole() == ScopeRole.REPORTER);
    }
    /** Approving is for admins and for reviewers whose scope entity is a strict ancestor of the submitting entity. */
    private boolean canReview(AppUser u, OrgEntity e) {
        if (isAdmin(u)) return true;
        return scopes.findByUserId(u.getId()).stream().anyMatch(sc -> sc.getScopeRole() == ScopeRole.REVIEWER
            && !sc.getEntityId().equals(e.getId()) && covers(sc, e));
    }

    private boolean isAssigned(Long modelId, OrgEntity e) {
        for (Assignment a : assignments.findByModelId(modelId)) {
            if (a.getEntityId().equals(e.getId())) return true;
            if (a.getMode() == AssignMode.DESCENDANTS && e.getPath().startsWith(entity(a.getEntityId()).getPath())) return true;
        }
        return false;
    }

    // ---- filling --------------------------------------------------------------------------------------------

    /** Returns the entity's grid for a period (empty if not started). */
    @Transactional(readOnly = true)
    public Grid entry(Long uid, Long periodId, Long entityId) {
        AppUser u = user(uid);
        Period p = period(periodId);
        OrgEntity e = entity(entityId);
        if (!canRead(u, e)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        Optional<Submission> sub = submissions.findByPeriodIdAndEntityId(periodId, entityId);
        ModelVersion v = sub.map(s -> version(s.getVersionId()))
            .orElseGet(() -> modelService.published(p.getModelId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "model.notPublished")));
        ModelService.Structure st = modelService.structure(v);
        boolean recordShape = models.findById(p.getModelId()).map(m -> m.getShape() == Shape.RECORDS).orElse(false);
        Map<String, Map<String, BigDecimal>> values = recordShape ? new LinkedHashMap<>()
            : calculate(p, Set.of(entityId), EnumSet.allOf(SubmissionStatus.class), true, st).values();
        List<RecordRow> recs = recordShape && sub.isPresent() ? recordRows(sub.get().getId(), st) : null;
        boolean editable = sub.isPresent() && canFill(u, e) && p.getStatus() == PeriodStatus.OPEN
            && (sub.get().getStatus() == SubmissionStatus.DRAFT || sub.get().getStatus() == SubmissionStatus.RETURNED);
        return new Grid(p.getModelId(), p.getId(), entityId, sub.map(Submission::getId).orElse(null),
            sub.map(Submission::getStatus).orElse(null), sub.map(Submission::getComment).orElse(null), editable,
            rowInfos(st), colInfos(st), values, sub.isPresent() ? 1 : 0,
            recordShape ? "RECORDS" : "GRID", recs, null);
    }

    /** Starts (or returns) the entity's draft for a period. */
    @Transactional
    public Grid start(Long uid, Long periodId, Long entityId) {
        AppUser u = user(uid);
        Period p = period(periodId);
        OrgEntity e = entity(entityId);
        if (!canFill(u, e)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (p.getStatus() != PeriodStatus.OPEN) throw new ResponseStatusException(HttpStatus.CONFLICT, "period.closed");
        if (!isAssigned(p.getModelId(), e)) throw new ResponseStatusException(HttpStatus.CONFLICT, "model.notAssigned");
        if (submissions.findByPeriodIdAndEntityId(periodId, entityId).isEmpty()) {
            ModelVersion v = modelService.published(p.getModelId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "model.notPublished"));
            Submission s = new Submission();
            s.setPeriodId(periodId); s.setEntityId(entityId); s.setVersionId(v.getId());
            submissions.save(s);
        }
        return entry(uid, periodId, entityId);
    }

    @Transactional
    public Grid save(Long uid, Long submissionId, List<CellInput> inputs) {
        AppUser u = user(uid);
        Submission s = submission(submissionId);
        Period p = period(s.getPeriodId());
        OrgEntity e = entity(s.getEntityId());
        if (!canFill(u, e)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (p.getStatus() != PeriodStatus.OPEN) throw new ResponseStatusException(HttpStatus.CONFLICT, "period.closed");
        if (s.getStatus() != SubmissionStatus.DRAFT && s.getStatus() != SubmissionStatus.RETURNED) throw new ResponseStatusException(HttpStatus.CONFLICT, "submission.locked");
        ModelService.Structure st = modelService.structure(version(s.getVersionId()));
        Set<Long> rowIds = st.rows().stream().map(ModelRow::getId).collect(Collectors.toSet());
        Map<Long, ModelColumn> cols = st.columns().stream().collect(Collectors.toMap(ModelColumn::getId, c -> c));
        Map<String, CellValue> existing = new HashMap<>();
        for (CellValue c : cells.findBySubmissionId(s.getId())) existing.put(c.getRowId() + ":" + c.getColumnId(), c);
        Map<Long, String> rowCode = st.rows().stream().collect(Collectors.toMap(ModelRow::getId, ModelRow::getCode));
        List<String> diffs = new ArrayList<>();
        for (CellInput in : inputs) {
            ModelColumn col = cols.get(in.columnId());
            if (!rowIds.contains(in.rowId()) || col == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cell.invalid");
            if (col.getFormula() != null || col.getAccumulateOf() != null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cell.computed");
            CellValue cv = existing.get(in.rowId() + ":" + in.columnId());
            BigDecimal v = in.value() == null ? null : in.value().setScale(4, RoundingMode.HALF_UP);
            BigDecimal before = cv == null ? null : cv.getValue();
            if (cv == null) cells.save(new CellValue(s.getId(), in.rowId(), in.columnId(), v));
            else cv.setValue(v);
            if (before == null ? v != null : v == null || before.compareTo(v) != 0)
                diffs.add(rowCode.get(in.rowId()) + "." + col.getCode() + ": " + (before == null ? "∅" : before.stripTrailingZeros().toPlainString()) + " → " + (v == null ? "∅" : v.stripTrailingZeros().toPlainString()));
        }
        audit.cells(e.getName() + " · " + p.getLabel(), diffs);
        s.setStatus(SubmissionStatus.DRAFT);
        return entry(uid, s.getPeriodId(), s.getEntityId());
    }

    public record ImportReport(int cells, List<String> ignored, Grid grid) {}

    /** Fills a draft grid from an .xlsx laid out like the export: indicator code in column A, one column per model column (matched by code or name). */
    @Transactional
    public ImportReport importGrid(Long uid, Long submissionId, byte[] xlsx) {
        Submission s = submission(submissionId);
        ModelService.Structure st = modelService.structure(version(s.getVersionId()));
        List<List<String>> sheet = dev.statstrack.imports.XlsxReader.read(xlsx);
        if (sheet.size() < 2) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "import.empty");
        if (models.findById(period(s.getPeriodId()).getModelId()).map(m -> m.getShape() == dev.statstrack.model.Enums.Shape.RECORDS).orElse(false))
            return importRecords(uid, s, st, sheet);
        Map<String, ModelRow> rowByCode = new HashMap<>();
        for (ModelRow r : st.rows()) rowByCode.put(r.getCode().toLowerCase(), r);
        Map<Integer, ModelColumn> colAt = new HashMap<>();
        List<String> ignored = new ArrayList<>();
        List<String> head = sheet.get(0);
        for (int i = 1; i < head.size(); i++) {
            String h = head.get(i).trim().toLowerCase();
            if (h.isEmpty()) continue;
            ModelColumn match = st.columns().stream().filter(c -> c.getCode().toLowerCase().equals(h) || c.getName().toLowerCase().equals(h)).findFirst().orElse(null);
            if (match == null) { if (i > 2) ignored.add("column " + head.get(i)); continue; }
            if (match.getFormula() != null || match.getAccumulateOf() != null) { ignored.add("column " + head.get(i) + " (computed)"); continue; }
            colAt.put(i, match);
        }
        if (colAt.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "import.missingColumns");
        List<CellInput> inputs = new ArrayList<>();
        for (int r = 1; r < sheet.size(); r++) {
            List<String> row = sheet.get(r);
            String code = row.isEmpty() ? "" : row.get(0).trim().toLowerCase();
            if (code.isEmpty()) continue;
            ModelRow mr = rowByCode.get(code);
            if (mr == null) { ignored.add("row " + (r + 1) + ": " + row.get(0)); continue; }
            for (Map.Entry<Integer, ModelColumn> e : colAt.entrySet()) {
                if (e.getKey() >= row.size() || row.get(e.getKey()).isBlank()) continue;
                inputs.add(new CellInput(mr.getId(), e.getValue().getId(), dev.statstrack.imports.XlsxReader.number(row.get(e.getKey()))));
            }
        }
        Grid g = save(uid, submissionId, inputs);
        return new ImportReport(inputs.size(), ignored, g);
    }

    /** Record models: every sheet row becomes a new record appended after the existing ones; headers match field code or name. */
    private ImportReport importRecords(Long uid, Submission s, ModelService.Structure st, List<List<String>> sheet) {
        Map<Integer, ModelColumn> colAt = new HashMap<>();
        List<String> ignored = new ArrayList<>();
        List<String> head = sheet.get(0);
        for (int i = 0; i < head.size(); i++) {
            String h = head.get(i).trim().toLowerCase();
            if (h.isEmpty()) continue;
            ModelColumn match = st.columns().stream().filter(c -> c.getCode().toLowerCase().equals(h) || c.getName().toLowerCase().equals(h)).findFirst().orElse(null);
            if (match == null) ignored.add("column " + head.get(i)); else colAt.put(i, match);
        }
        if (colAt.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "import.missingColumns");
        List<RecordInput> all = new ArrayList<>();
        for (RecordRow r : recordRows(s.getId(), st)) all.add(new RecordInput(new LinkedHashMap<>(r.values())));
        int added = 0;
        for (int r = 1; r < sheet.size(); r++) {
            List<String> row = sheet.get(r);
            Map<String, String> values = new LinkedHashMap<>();
            for (Map.Entry<Integer, ModelColumn> e : colAt.entrySet())
                if (e.getKey() < row.size() && !row.get(e.getKey()).isBlank()) values.put(e.getValue().getCode(), row.get(e.getKey()).trim());
            if (values.isEmpty()) continue;
            all.add(new RecordInput(values)); added++;
        }
        Grid g = saveRecords(uid, s.getId(), all);
        return new ImportReport(added, ignored, g);
    }

    @Transactional
    public Grid transition(Long uid, Long submissionId, String action, String comment) {
        AppUser u = user(uid);
        Submission s = submission(submissionId);
        OrgEntity e = entity(s.getEntityId());
        Period p = period(s.getPeriodId());
        if (p.getStatus() != PeriodStatus.OPEN) throw new ResponseStatusException(HttpStatus.CONFLICT, "period.closed");
        switch (action) {
            case "submit" -> {
                if (!canFill(u, e)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                if (s.getStatus() != SubmissionStatus.DRAFT && s.getStatus() != SubmissionStatus.RETURNED) throw new ResponseStatusException(HttpStatus.CONFLICT, "submission.invalidState");
                s.setStatus(SubmissionStatus.SUBMITTED); s.setComment(null);
            }
            case "approve", "return" -> {
                if (!canReview(u, e)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                if (s.getStatus() != SubmissionStatus.SUBMITTED) throw new ResponseStatusException(HttpStatus.CONFLICT, "submission.invalidState");
                s.setStatus(action.equals("approve") ? SubmissionStatus.APPROVED : SubmissionStatus.RETURNED);
                s.setComment(comment);
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return entry(uid, s.getPeriodId(), s.getEntityId());
    }

    /** A period is overdue once its end date has passed and the entity has not submitted (or was sent back). */
    static boolean isOverdue(Period p, SubmissionStatus st) {
        if (p.getEndDate() == null || !p.getEndDate().isBefore(java.time.LocalDate.now())) return false;
        return st == null || st == SubmissionStatus.DRAFT || st == SubmissionStatus.RETURNED;
    }

    @Transactional(readOnly = true)
    public List<InboxItem> inbox(Long uid) {
        AppUser u = user(uid);
        List<InboxItem> out = new ArrayList<>();
        for (StatModel m : models.findAllByOrderByCode()) {
            for (Period p : periods.findByModelIdOrderByStartDateDesc(m.getId())) {
                if (p.getStatus() != PeriodStatus.OPEN) continue;
                for (OrgEntity e : entities.findAllByOrderByPath()) {
                    if (!canFill(u, e) || !isAssigned(m.getId(), e)) continue;
                    SubmissionStatus st = submissions.findByPeriodIdAndEntityId(p.getId(), e.getId()).map(Submission::getStatus).orElse(null);
                    out.add(new InboxItem(m.getId(), m.getCode(), m.getName(), p.getId(), p.getLabel(), e.getId(), e.getName(), st,
                            p.getEndDate(), isOverdue(p, st)));
                }
            }
        }
        return out;
    }

    // ---- consolidation --------------------------------------------------------------------------------------

    /** Aggregates every submitted/approved grid of the entity's subtree, using each row's aggregation rule. */
    @Transactional(readOnly = true)
    public Grid summary(Long uid, Long periodId, Long entityId) {
        AppUser u = user(uid);
        Period p = period(periodId);
        OrgEntity root = entity(entityId);
        if (!canRead(u, root)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        ModelVersion v = modelService.published(p.getModelId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "model.notPublished"));
        ModelService.Structure target = modelService.structure(v);
        Set<Long> subtree = entities.findByPathStartingWithOrderByPath(root.getPath()).stream().map(OrgEntity::getId).collect(Collectors.toSet());
        boolean recordShape = models.findById(p.getModelId()).map(m -> m.getShape() == Shape.RECORDS).orElse(false);
        if (recordShape) return recordSummary(p, entityId, subtree, target);
        Calc calc = calculate(p, subtree, EnumSet.of(SubmissionStatus.SUBMITTED, SubmissionStatus.APPROVED), false, target);
        Map<String, Map<String, BigDecimal>> values = calc.values();
        List<Submission> subs = calc.submissions();
        return new Grid(p.getModelId(), p.getId(), entityId, null, null, null, false, rowInfos(target), colInfos(target), values, subs.size(), "GRID", null, null);
    }

    /**
     * Rolls the periods that start inside a month (typically daily ones) into one grid: every typed column is
     * combined across periods with the row's aggregation rule, then formulas are recomputed on the rolled-up
     * values; accumulated columns keep the value of the month's last period.
     */
    @Transactional(readOnly = true)
    public Grid monthlySummary(Long uid, Long modelId, String month, Long entityId) {
        AppUser u = user(uid);
        OrgEntity root = entity(entityId);
        if (!canRead(u, root)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        java.time.YearMonth ym;
        try { ym = java.time.YearMonth.parse(month); } catch (java.time.format.DateTimeParseException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "month.invalid"); }
        if (models.findById(modelId).map(m -> m.getShape() == Shape.RECORDS).orElse(true)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "month.gridOnly");
        ModelVersion v = modelService.published(modelId).orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "model.notPublished"));
        ModelService.Structure target = modelService.structure(v);
        Set<Long> subtree = entities.findByPathStartingWithOrderByPath(root.getPath()).stream().map(OrgEntity::getId).collect(Collectors.toSet());
        List<Period> inMonth = periods.findByModelIdOrderByStartDateDesc(modelId).stream()
            .filter(q -> !q.getStartDate().isBefore(ym.atDay(1)) && !q.getStartDate().isAfter(ym.atEndOfMonth()))
            .sorted(Comparator.comparing(Period::getStartDate)).toList();
        Map<String, Map<String, List<BigDecimal>>> parts = new LinkedHashMap<>();
        Map<String, Map<String, BigDecimal>> last = new HashMap<>();
        int contributors = 0;
        for (Period q : inMonth) {
            Calc calc = calculate(q, subtree, EnumSet.of(SubmissionStatus.SUBMITTED, SubmissionStatus.APPROVED), false, target);
            contributors += calc.submissions().size();
            calc.values().forEach((row, cols) -> cols.forEach((col, val) -> {
                parts.computeIfAbsent(row, k -> new LinkedHashMap<>()).computeIfAbsent(col, k -> new ArrayList<>()).add(val);
                last.computeIfAbsent(row, k -> new HashMap<>()).put(col, val);
            }));
        }
        Map<String, Map<String, BigDecimal>> values = new LinkedHashMap<>();
        for (ModelRow r : target.rows()) {
            Map<String, BigDecimal> out = values.computeIfAbsent(r.getCode(), k -> new LinkedHashMap<>());
            for (ModelColumn c : target.columns()) {
                if (c.getFormula() != null) continue;
                List<BigDecimal> xs = parts.getOrDefault(r.getCode(), Map.of()).get(c.getCode());
                if (xs == null || xs.isEmpty()) continue;
                BigDecimal val = c.getAccumulateOf() != null ? last.get(r.getCode()).get(c.getCode())
                    : r.getAggregation() == Aggregation.NONE ? xs.get(xs.size() - 1) : aggregate(r.getAggregation(), xs);
                if (val != null) out.put(c.getCode(), val);
            }
        }
        applyFormulas(values, target);
        return new Grid(modelId, null, entityId, null, null, null, false, rowInfos(target), colInfos(target), values, contributors, "GRID", null, null);
    }

    static BigDecimal aggregate(Aggregation a, List<BigDecimal> xs) {
        if (xs == null || xs.isEmpty() || a == Aggregation.NONE) return null;
        return switch (a) {
            case SUM -> xs.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            case AVG -> xs.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(xs.size()), 4, RoundingMode.HALF_UP);
            case MIN -> xs.stream().min(Comparator.naturalOrder()).orElse(null);
            case MAX -> xs.stream().max(Comparator.naturalOrder()).orElse(null);
            case NONE -> null;
        };
    }

    // ---- helpers --------------------------------------------------------------------------------------------

    // ---- record-shaped models (free rows) -------------------------------------------------------------------

    private List<RecordRow> recordRows(Long submissionId, ModelService.Structure st) {
        List<SubmissionRecord> recs = records.findBySubmissionIdOrderByPosition(submissionId);
        if (recs.isEmpty()) return List.of();
        Map<Long, ModelColumn> cols = st.columns().stream().collect(Collectors.toMap(ModelColumn::getId, c -> c));
        Map<Long, Map<String, String>> byRecord = new HashMap<>();
        for (RecordValue v : recordValues.findByRecordIdIn(recs.stream().map(SubmissionRecord::getId).toList())) {
            ModelColumn c = cols.get(v.getColumnId());
            if (c == null) continue;
            String text = v.getValueNumber() != null ? v.getValueNumber().stripTrailingZeros().toPlainString() : v.getValueText();
            if (text != null) byRecord.computeIfAbsent(v.getRecordId(), k -> new LinkedHashMap<>()).put(c.getCode(), text);
        }
        return recs.stream().map(r -> new RecordRow(r.getId(), byRecord.getOrDefault(r.getId(), Map.of()))).toList();
    }

    /** Replaces all records of a draft submission. Values are validated against each column's data type. */
    @Transactional
    public Grid saveRecords(Long uid, Long submissionId, List<RecordInput> inputs) {
        AppUser u = user(uid);
        Submission s = submission(submissionId);
        Period p = period(s.getPeriodId());
        OrgEntity e = entity(s.getEntityId());
        if (!canFill(u, e)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (p.getStatus() != PeriodStatus.OPEN) throw new ResponseStatusException(HttpStatus.CONFLICT, "period.closed");
        if (s.getStatus() != SubmissionStatus.DRAFT && s.getStatus() != SubmissionStatus.RETURNED) throw new ResponseStatusException(HttpStatus.CONFLICT, "submission.locked");
        if (models.findById(p.getModelId()).map(m -> m.getShape() != Shape.RECORDS).orElse(true)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "records.notRecordModel");
        ModelService.Structure st = modelService.structure(version(s.getVersionId()));
        Map<String, ModelColumn> byCode = st.columns().stream().collect(Collectors.toMap(ModelColumn::getCode, c -> c));
        List<SubmissionRecord> old = records.findBySubmissionIdOrderByPosition(s.getId());
        if (!old.isEmpty()) { recordValues.deleteByRecordIdIn(old.stream().map(SubmissionRecord::getId).toList()); recordValues.flush(); records.deleteBySubmissionId(s.getId()); records.flush(); }
        int pos = 0;
        for (RecordInput in : inputs) {
            SubmissionRecord r = records.save(new SubmissionRecord(s.getId(), pos++));
            for (Map.Entry<String, String> en : in.values().entrySet()) {
                ModelColumn c = byCode.get(en.getKey());
                String raw = en.getValue() == null ? "" : en.getValue().trim();
                if (c == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cell.invalid");
                if (raw.isEmpty()) continue;
                try {
                    switch (c.getDataType()) {
                        case "NUMBER" -> recordValues.save(new RecordValue(r.getId(), c.getId(), new BigDecimal(raw).setScale(4, RoundingMode.HALF_UP), null));
                        case "DATE" -> recordValues.save(new RecordValue(r.getId(), c.getId(), null, java.time.LocalDate.parse(raw).toString()));
                        default -> recordValues.save(new RecordValue(r.getId(), c.getId(), null, raw.length() > 500 ? raw.substring(0, 500) : raw));
                    }
                } catch (NumberFormatException | java.time.format.DateTimeParseException ex) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "record.value.invalid");
                }
            }
        }
        s.setStatus(SubmissionStatus.DRAFT);
        return entry(uid, s.getPeriodId(), s.getEntityId());
    }

    /** Parent view of a record model: how many records the subtree reported and the sum of each numeric column. */
    private Grid recordSummary(Period p, Long entityId, Set<Long> subtree, ModelService.Structure st) {
        List<Submission> subs = submissions.findByPeriodId(p.getId()).stream()
            .filter(s -> subtree.contains(s.getEntityId()) && (s.getStatus() == SubmissionStatus.SUBMITTED || s.getStatus() == SubmissionStatus.APPROVED)).toList();
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        totals.put("__count", BigDecimal.ZERO);
        Map<Long, ModelColumn> numeric = new HashMap<>();
        for (ModelColumn c : st.columns()) if ("NUMBER".equals(c.getDataType())) { numeric.put(c.getId(), c); totals.put(c.getCode(), BigDecimal.ZERO); }
        if (!subs.isEmpty()) {
            List<SubmissionRecord> recs = records.findBySubmissionIdIn(subs.stream().map(Submission::getId).toList());
            totals.put("__count", BigDecimal.valueOf(recs.size()));
            if (!recs.isEmpty()) for (RecordValue v : recordValues.findByRecordIdIn(recs.stream().map(SubmissionRecord::getId).toList())) {
                ModelColumn c = numeric.get(v.getColumnId());
                if (c != null && v.getValueNumber() != null) totals.merge(c.getCode(), v.getValueNumber(), BigDecimal::add);
            }
        }
        return new Grid(p.getModelId(), p.getId(), entityId, null, null, null, false, List.of(), colInfos(st), Map.of(), subs.size(), "RECORDS", null, totals);
    }

    private record Calc(Map<String, Map<String, BigDecimal>> values, List<Submission> submissions) {}

    /**
     * Values of one period over a set of entities: typed cells aggregated by each row's rule (or taken as is when
     * {@code own}), then formula columns, then accumulated columns (running totals over earlier periods), then
     * the formulas that depend on those running totals.
     */
    private Calc calculate(Period p, Set<Long> entityIds, Set<SubmissionStatus> statuses, boolean own, ModelService.Structure target) {
        Map<String, Map<String, BigDecimal>> values = new LinkedHashMap<>();
        List<Submission> subs = collect(p, entityIds, statuses, own, target, values);
        applyFormulas(values, target);
        boolean hasAccum = target.columns().stream().anyMatch(c -> c.getAccumulateOf() != null);
        if (hasAccum) {
            Map<String, List<Map<String, Map<String, BigDecimal>>>> perColumn = new HashMap<>();
            for (Period q : periods.findByModelIdOrderByStartDateDesc(p.getModelId())) {
                if (q.getStartDate().isAfter(p.getStartDate())) continue;
                Map<String, Map<String, BigDecimal>> qv = new LinkedHashMap<>();
                if (q.getId().equals(p.getId())) qv = values;
                else { collect(q, entityIds, statuses, own, target, qv); applyFormulas(qv, target); }
                for (ModelColumn c : target.columns()) {
                    if (c.getAccumulateOf() == null) continue;
                    if ("YEAR".equals(c.getAccumulateScope()) && q.getStartDate().getYear() != p.getStartDate().getYear()) continue;
                    // PREV_YEAR is a comparative, not a running total: only the period one year earlier counts
                    if ("PREV_YEAR".equals(c.getAccumulateScope()) && !q.getStartDate().equals(p.getStartDate().minusYears(1))) continue;
                    perColumn.computeIfAbsent(c.getCode(), k -> new ArrayList<>()).add(qv);
                }
            }
            for (ModelRow r : target.rows()) {
                Map<String, BigDecimal> rowVals = values.computeIfAbsent(r.getCode(), k -> new LinkedHashMap<>());
                for (ModelColumn c : target.columns()) {
                    if (c.getAccumulateOf() == null) continue;
                    BigDecimal sum = null;
                    for (Map<String, Map<String, BigDecimal>> qv : perColumn.getOrDefault(c.getCode(), List.of())) {
                        BigDecimal x = qv.getOrDefault(r.getCode(), Map.of()).get(c.getAccumulateOf());
                        if (x != null) sum = sum == null ? x : sum.add(x);
                    }
                    if (sum != null) rowVals.put(c.getCode(), sum);
                }
            }
            applyFormulas(values, target);
        }
        values.values().removeIf(Map::isEmpty);
        return new Calc(values, subs);
    }

    /** Aggregates the typed cells of the matching submissions into {@code out}, keyed by row/column code. */
    private List<Submission> collect(Period p, Set<Long> entityIds, Set<SubmissionStatus> statuses, boolean own,
                                     ModelService.Structure target, Map<String, Map<String, BigDecimal>> out) {
        List<Submission> subs = submissions.findByPeriodId(p.getId()).stream()
            .filter(s -> entityIds.contains(s.getEntityId()) && statuses.contains(s.getStatus())).toList();
        Map<Long, Map<Long, String>> rowCodes = new HashMap<>(), colCodes = new HashMap<>();
        Map<Long, Submission> byId = subs.stream().collect(Collectors.toMap(Submission::getId, s -> s));
        Map<String, List<BigDecimal>> collected = new HashMap<>();
        if (!byId.isEmpty()) {
            for (CellValue c : cells.findBySubmissionIdIn(byId.keySet())) {
                if (c.getValue() == null) continue;
                Long vid = byId.get(c.getSubmissionId()).getVersionId();
                rowCodes.computeIfAbsent(vid, k -> rows.findByVersionIdOrderBySortOrder(k).stream().collect(Collectors.toMap(ModelRow::getId, ModelRow::getCode)));
                colCodes.computeIfAbsent(vid, k -> columns.findByVersionIdOrderBySortOrder(k).stream().collect(Collectors.toMap(ModelColumn::getId, ModelColumn::getCode)));
                collected.computeIfAbsent(rowCodes.get(vid).get(c.getRowId()) + "|" + colCodes.get(vid).get(c.getColumnId()), k -> new ArrayList<>()).add(c.getValue());
            }
        }
        for (ModelRow r : target.rows()) {
            for (ModelColumn c : target.columns()) {
                if (c.getFormula() != null || c.getAccumulateOf() != null) continue;
                List<BigDecimal> xs = collected.get(r.getCode() + "|" + c.getCode());
                BigDecimal v = own ? (xs == null || xs.isEmpty() ? null : xs.get(0)) : aggregate(r.getAggregation(), xs);
                if (v != null) out.computeIfAbsent(r.getCode(), k -> new LinkedHashMap<>()).put(c.getCode(), v);
            }
        }
        return subs;
    }

    /** Fills the formula columns of every row from the typed/aggregated ones. */
    private void applyFormulas(Map<String, Map<String, BigDecimal>> values, ModelService.Structure st) {
        for (ModelRow r : st.rows()) {
            Map<String, BigDecimal> rowVals = values.computeIfAbsent(r.getCode(), k -> new LinkedHashMap<>());
            for (ModelColumn c : st.columns()) {
                if (c.getFormula() == null) continue;
                BigDecimal v = FormulaEvaluator.evaluate(c.getFormula(), rowVals);
                if (v != null) rowVals.put(c.getCode(), v); else rowVals.remove(c.getCode());
            }
        }
    }

    private List<RowInfo> rowInfos(ModelService.Structure st) {
        Map<Long, ModelRow> byId = st.rows().stream().collect(Collectors.toMap(ModelRow::getId, r -> r));
        return st.rows().stream().map(r -> {
            int level = 0; for (Long p = r.getParentId(); p != null; p = byId.get(p).getParentId()) level++;
            return new RowInfo(r.getId(), r.getParentId(), r.getCode(), r.getName(), r.getUnit(), level);
        }).toList();
    }
    private List<ColInfo> colInfos(ModelService.Structure st) {
        return st.columns().stream().map(c -> new ColInfo(c.getId(), c.getCode(), c.getName(), c.getFormula(), c.getAccumulateOf(), c.getDataType())).toList();
    }
    private Period period(Long id) { return periods.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "period.notFound")); }
    private Submission submission(Long id) { return submissions.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)); }
    private ModelVersion version(Long id) { return modelService.structureVersion(id); }
}
