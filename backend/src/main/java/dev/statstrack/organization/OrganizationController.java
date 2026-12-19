package dev.statstrack.organization;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class OrganizationController {
    public record TypeDto(Long id, String code, String name) {}
    public record TypeForm(@NotBlank String code, @NotBlank String name) {}
    public record EntityDto(Long id, Long typeId, Long parentId, String code, String name, String path, int level, boolean active) {}
    public record EntityForm(@NotNull Long typeId, Long parentId, @NotBlank String code, @NotBlank String name, Boolean active) {}
    public record MoveForm(Long parentId) {}

    private static final String WRITE = "hasAnyRole('ADMIN','SUPERADMIN')";
    private final EntityTypeRepository types;
    private final OrgEntityRepository entities;

    public OrganizationController(EntityTypeRepository types, OrgEntityRepository entities) {
        this.types = types; this.entities = entities;
    }

    @GetMapping("/entity-types")
    public List<TypeDto> listTypes() { return types.findAllByOrderByCode().stream().map(t -> new TypeDto(t.getId(), t.getCode(), t.getName())).toList(); }

    @PostMapping("/entity-types") @PreAuthorize(WRITE) @ResponseStatus(HttpStatus.CREATED)
    public TypeDto createType(@Valid @RequestBody TypeForm f) {
        if (types.existsByCode(f.code())) throw conflict("code.duplicate");
        EntityType t = types.save(new EntityType(f.code(), f.name()));
        return new TypeDto(t.getId(), t.getCode(), t.getName());
    }

    @PutMapping("/entity-types/{id}") @PreAuthorize(WRITE) @Transactional
    public TypeDto updateType(@PathVariable Long id, @Valid @RequestBody TypeForm f) {
        EntityType t = types.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        t.setName(f.name());
        return new TypeDto(t.getId(), t.getCode(), t.getName());
    }

    @DeleteMapping("/entity-types/{id}") @PreAuthorize(WRITE) @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteType(@PathVariable Long id) {
        if (entities.existsByTypeId(id)) throw conflict("type.inUse");
        types.deleteById(id);
    }

    @GetMapping("/entities")
    public List<EntityDto> list() { return entities.findAllByOrderByPath().stream().map(OrganizationController::dto).toList(); }

    @PostMapping("/entities") @PreAuthorize(WRITE) @Transactional @ResponseStatus(HttpStatus.CREATED)
    public EntityDto create(@Valid @RequestBody EntityForm f) {
        if (entities.existsByCode(f.code())) throw conflict("code.duplicate");
        types.findById(f.typeId()).orElseThrow(() -> conflict("type.invalid"));
        OrgEntity parent = f.parentId() == null ? null : entities.findById(f.parentId()).orElseThrow(() -> conflict("parent.invalid"));
        OrgEntity e = entities.save(new OrgEntity(f.typeId(), f.parentId(), f.code(), f.name()));
        e.setPath((parent == null ? "/" : parent.getPath()) + e.getId() + "/");
        e.setLevel(parent == null ? 0 : parent.getLevel() + 1);
        return dto(e);
    }

    @PutMapping("/entities/{id}") @PreAuthorize(WRITE) @Transactional
    public EntityDto update(@PathVariable Long id, @Valid @RequestBody EntityForm f) {
        OrgEntity e = find(id);
        e.setName(f.name()); e.setCode(f.code()); e.setTypeId(f.typeId());
        if (f.active() != null) e.setActive(f.active());
        return dto(e);
    }

    /** Moves a branch under a new parent, rewriting the materialized path and level of every descendant. */
    @PutMapping("/entities/{id}/move") @PreAuthorize(WRITE) @Transactional
    public EntityDto move(@PathVariable Long id, @RequestBody MoveForm f) {
        OrgEntity e = find(id);
        OrgEntity parent = f.parentId() == null ? null : find(f.parentId());
        if (parent != null && parent.getPath().startsWith(e.getPath())) throw conflict("move.cycle");
        String oldPrefix = e.getPath();
        String newPrefix = (parent == null ? "/" : parent.getPath()) + e.getId() + "/";
        int levelDelta = (parent == null ? 0 : parent.getLevel() + 1) - e.getLevel();
        for (OrgEntity d : entities.findByPathStartingWithOrderByPath(oldPrefix)) {
            d.setPath(newPrefix + d.getPath().substring(oldPrefix.length()));
            d.setLevel(d.getLevel() + levelDelta);
        }
        e.setParentId(f.parentId());
        return dto(e);
    }

    @DeleteMapping("/entities/{id}") @PreAuthorize(WRITE) @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (entities.existsByParentId(id)) throw conflict("entity.hasChildren");
        entities.deleteById(id);
    }

    private OrgEntity find(Long id) { return entities.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)); }
    private static ResponseStatusException conflict(String k) { return new ResponseStatusException(HttpStatus.CONFLICT, k); }
    private static EntityDto dto(OrgEntity e) {
        return new EntityDto(e.getId(), e.getTypeId(), e.getParentId(), e.getCode(), e.getName(), e.getPath(), e.getLevel(), e.isActive());
    }
}
