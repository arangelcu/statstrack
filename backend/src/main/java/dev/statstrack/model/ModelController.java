package dev.statstrack.model;

import dev.statstrack.model.Enums.*;
import dev.statstrack.model.ModelService.*;
import dev.statstrack.model.Repos.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Configuration module: models, structure, assignment to entities and periods. */
@RestController
@RequestMapping("/api/models")
public class ModelController {
    public record ModelDto(Long id, String code, String name, Periodicity periodicity, Shape shape) {}
    public record ModelForm(@NotBlank String code, @NotBlank String name, @NotNull Periodicity periodicity, Shape shape) {}
    public record RowDto(Long id, Long parentId, String code, String name, String unit, Aggregation aggregation) {}
    public record ColumnDto(Long id, String code, String name, String formula, String accumulateOf, String accumulateScope, String dataType) {}
    public record StructureDto(Long versionId, int number, VersionStatus status, List<RowDto> rows, List<ColumnDto> columns) {}
    public record StructureForm(@NotNull List<RowSpec> rows, @NotNull List<ColumnSpec> columns) {}
    public record ImportRowsForm(@NotNull Long nomenclatorId, Aggregation aggregation, String unit) {}
    public record AssignmentDto(Long id, Long entityId, AssignMode mode) {}
    public record AssignmentForm(@NotNull Long entityId, @NotNull AssignMode mode) {}
    public record PeriodDto(Long id, Long modelId, String label, LocalDate startDate, LocalDate endDate, LocalDate dueDate, PeriodStatus status) {}
    public record GenerateForm(@NotNull LocalDate from, @NotNull LocalDate to, Integer dueDays) {}
    public record PeriodForm(@NotBlank String label, LocalDate startDate, LocalDate endDate, LocalDate dueDate) {}

    private static final String WRITE = "hasAnyRole('ADMIN','SUPERADMIN','DESIGNER')";
    private final Models models; private final ModelService service;
    private final Assignments assignments; private final Periods periods;

    public ModelController(Models models, ModelService service, Assignments assignments, Periods periods) {
        this.models = models; this.service = service; this.assignments = assignments; this.periods = periods;
    }

    @GetMapping
    public List<ModelDto> list() { return models.findAllByOrderByCode().stream().map(ModelController::dto).toList(); }

    @PostMapping @PreAuthorize(WRITE) @ResponseStatus(HttpStatus.CREATED)
    public ModelDto create(@Valid @RequestBody ModelForm f) {
        if (models.existsByCode(f.code())) throw new ResponseStatusException(HttpStatus.CONFLICT, "code.duplicate");
        StatModel m = new StatModel(f.code(), f.name(), f.periodicity());
        if (f.shape() != null) m.setShape(f.shape());
        return dto(models.save(m));
    }

    @GetMapping("/{id}")
    public ModelDto get(@PathVariable Long id) { return dto(service.model(id)); }

    @GetMapping("/{id}/structure")
    public StructureDto structure(@PathVariable Long id) {
        service.model(id);
        ModelVersion v = service.latest(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "version.none"));
        return toDto(service.structure(v));
    }

    @PutMapping("/{id}/structure") @PreAuthorize(WRITE)
    public StructureDto saveStructure(@PathVariable Long id, @Valid @RequestBody StructureForm f) {
        return toDto(service.saveStructure(id, f.rows(), f.columns()));
    }

    @PostMapping("/{id}/structure/rows-from-nomenclator") @PreAuthorize(WRITE)
    public StructureDto rowsFromNomenclator(@PathVariable Long id, @Valid @RequestBody ImportRowsForm f) {
        return toDto(service.importRowsFromNomenclator(id, f.nomenclatorId(), f.aggregation(), f.unit()));
    }

    @PostMapping("/{id}/publish") @PreAuthorize(WRITE)
    public StructureDto publish(@PathVariable Long id) {
        return toDto(service.structure(service.publish(id)));
    }

    @GetMapping("/{id}/assignments")
    public List<AssignmentDto> assignments(@PathVariable Long id) {
        return assignments.findByModelId(id).stream().map(a -> new AssignmentDto(a.getId(), a.getEntityId(), a.getMode())).toList();
    }

    @PostMapping("/{id}/assignments") @PreAuthorize(WRITE) @Transactional @ResponseStatus(HttpStatus.CREATED)
    public AssignmentDto assign(@PathVariable Long id, @Valid @RequestBody AssignmentForm f) {
        service.model(id);
        Assignment a = assignments.findByModelIdAndEntityId(id, f.entityId()).orElseGet(() -> new Assignment(id, f.entityId(), f.mode()));
        a.setMode(f.mode());
        a = assignments.save(a);
        return new AssignmentDto(a.getId(), a.getEntityId(), a.getMode());
    }

    @DeleteMapping("/assignments/{assignmentId}") @PreAuthorize(WRITE) @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unassign(@PathVariable Long assignmentId) { assignments.deleteById(assignmentId); }

    @GetMapping("/{id}/periods")
    public List<PeriodDto> periods(@PathVariable Long id) { return periods.findByModelIdOrderByStartDateDesc(id).stream().map(ModelController::dto).toList(); }

    @PostMapping("/{id}/periods") @PreAuthorize(WRITE) @ResponseStatus(HttpStatus.CREATED)
    public PeriodDto openPeriod(@PathVariable Long id, @Valid @RequestBody PeriodForm f) {
        StatModel model = service.model(id);
        if (service.published(id).isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "model.notPublished");
        if (periods.existsByModelIdAndLabel(id, f.label())) throw new ResponseStatusException(HttpStatus.CONFLICT, "code.duplicate");
        // Event models are not tied to a calendar: a named occurrence needs no dates (today is used); calendar models do.
        boolean event = model.getPeriodicity() == Periodicity.E;
        if (!event && (f.startDate() == null || f.endDate() == null)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "period.datesRequired");
        LocalDate start = f.startDate() != null ? f.startDate() : LocalDate.now();
        LocalDate end = f.endDate() != null ? f.endDate() : start;
        Period p = new Period();
        p.setModelId(id); p.setLabel(f.label()); p.setStartDate(start); p.setEndDate(end); p.setDueDate(f.dueDate());
        return dto(periods.save(p));
    }

    /** Creates every period of the model's periodicity between two dates (existing labels are skipped). */
    @PostMapping("/{id}/periods/generate") @PreAuthorize(WRITE) @Transactional @ResponseStatus(HttpStatus.CREATED)
    public List<PeriodDto> generatePeriods(@PathVariable Long id, @Valid @RequestBody GenerateForm f) {
        StatModel m = service.model(id);
        if (service.published(id).isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "model.notPublished");
        List<PeriodGenerator.Slot> slots;
        try { slots = PeriodGenerator.generate(m.getPeriodicity(), f.from(), f.to()); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "period.range.invalid"); }
        return slots.stream().filter(sl -> !periods.existsByModelIdAndLabel(id, sl.label())).map(sl -> {
            Period p = new Period();
            p.setModelId(id); p.setLabel(sl.label()); p.setStartDate(sl.start()); p.setEndDate(sl.end());
            if (f.dueDays() != null) p.setDueDate(sl.end().plusDays(f.dueDays()));
            return dto(periods.save(p));
        }).toList();
    }

    @PutMapping("/periods/{periodId}/close") @PreAuthorize(WRITE) @Transactional
    public PeriodDto closePeriod(@PathVariable Long periodId) {
        Period p = periods.findById(periodId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        p.setStatus(PeriodStatus.CLOSED);
        return dto(p);
    }

    private static ModelDto dto(StatModel m) { return new ModelDto(m.getId(), m.getCode(), m.getName(), m.getPeriodicity(), m.getShape()); }
    private static PeriodDto dto(Period p) { return new PeriodDto(p.getId(), p.getModelId(), p.getLabel(), p.getStartDate(), p.getEndDate(), p.getDueDate(), p.getStatus()); }
    private static StructureDto toDto(Structure s) {
        return new StructureDto(s.version().getId(), s.version().getNumber(), s.version().getStatus(),
            s.rows().stream().map(r -> new RowDto(r.getId(), r.getParentId(), r.getCode(), r.getName(), r.getUnit(), r.getAggregation())).toList(),
            s.columns().stream().map(c -> new ColumnDto(c.getId(), c.getCode(), c.getName(), c.getFormula(), c.getAccumulateOf(), c.getAccumulateScope(), c.getDataType())).toList());
    }
}
