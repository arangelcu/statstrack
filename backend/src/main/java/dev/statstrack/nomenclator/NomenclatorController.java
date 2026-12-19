package dev.statstrack.nomenclator;

import dev.statstrack.nomenclator.Nomenclator.Structure;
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
@RequestMapping("/api/nomenclators")
public class NomenclatorController {
    public record NomenclatorDto(Long id, String code, String name, Structure structure) {}
    public record NomenclatorForm(@NotBlank String code, @NotBlank String name, @NotNull Structure structure) {}
    public record ItemDto(Long id, Long nomenclatorId, Long parentId, String code, String name,
                          int sortOrder, String path, boolean active) {}
    public record ItemForm(Long parentId, @NotBlank String code, @NotBlank String name, Integer sortOrder, Boolean active) {}

    private static final String WRITE = "hasAnyRole('ADMIN','SUPERADMIN')";
    private final NomenclatorRepository noms;
    private final NomenclatorItemRepository items;

    public NomenclatorController(NomenclatorRepository noms, NomenclatorItemRepository items) {
        this.noms = noms; this.items = items;
    }

    @GetMapping
    public List<NomenclatorDto> list() { return noms.findAllByOrderByCode().stream().map(NomenclatorController::dto).toList(); }

    @PostMapping @PreAuthorize(WRITE) @ResponseStatus(HttpStatus.CREATED)
    public NomenclatorDto create(@Valid @RequestBody NomenclatorForm f) {
        if (noms.existsByCode(f.code())) throw conflict("code.duplicate");
        return dto(noms.save(new Nomenclator(f.code(), f.name(), f.structure())));
    }

    @PutMapping("/{id}") @PreAuthorize(WRITE) @Transactional
    public NomenclatorDto rename(@PathVariable Long id, @Valid @RequestBody NomenclatorForm f) {
        Nomenclator n = find(id);
        n.setName(f.name());
        return dto(n);
    }

    @DeleteMapping("/{id}") @PreAuthorize(WRITE) @Transactional @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        Nomenclator n = find(id);
        if (!items.findByNomenclatorIdOrderBySortOrderAscCodeAsc(id).isEmpty()) throw conflict("nomenclator.notEmpty");
        noms.delete(n);
    }

    @GetMapping("/{id}/items")
    public List<ItemDto> listItems(@PathVariable Long id) {
        find(id);
        return items.findByNomenclatorIdOrderBySortOrderAscCodeAsc(id).stream().map(NomenclatorController::dto).toList();
    }

    @PostMapping("/{id}/items") @PreAuthorize(WRITE) @Transactional @ResponseStatus(HttpStatus.CREATED)
    public ItemDto createItem(@PathVariable Long id, @Valid @RequestBody ItemForm f) {
        Nomenclator n = find(id);
        if (items.existsByNomenclatorIdAndCode(id, f.code())) throw conflict("code.duplicate");
        String parentPath = "/";
        if (f.parentId() != null) {
            if (n.getStructure() == Structure.LINEAR) throw conflict("nomenclator.linear");
            NomenclatorItem p = findItem(f.parentId());
            if (!p.getNomenclatorId().equals(id)) throw conflict("parent.invalid");
            parentPath = p.getPath();
        }
        NomenclatorItem it = items.save(new NomenclatorItem(id, f.parentId(), f.code(), f.name(),
            f.sortOrder() == null ? 0 : f.sortOrder()));
        it.setPath(parentPath + it.getId() + "/");
        return dto(it);
    }

    @PutMapping("/items/{itemId}") @PreAuthorize(WRITE) @Transactional
    public ItemDto updateItem(@PathVariable Long itemId, @Valid @RequestBody ItemForm f) {
        NomenclatorItem it = findItem(itemId);
        it.setCode(f.code()); it.setName(f.name());
        if (f.sortOrder() != null) it.setSortOrder(f.sortOrder());
        if (f.active() != null) it.setActive(f.active());
        return dto(it);
    }

    @DeleteMapping("/items/{itemId}") @PreAuthorize(WRITE) @Transactional @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(@PathVariable Long itemId) {
        NomenclatorItem it = findItem(itemId);
        if (items.existsByParentId(itemId)) throw conflict("item.hasChildren");
        items.delete(it);
    }

    private Nomenclator find(Long id) {
        return noms.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    private NomenclatorItem findItem(Long id) {
        return items.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    private static ResponseStatusException conflict(String key) { return new ResponseStatusException(HttpStatus.CONFLICT, key); }
    private static NomenclatorDto dto(Nomenclator n) { return new NomenclatorDto(n.getId(), n.getCode(), n.getName(), n.getStructure()); }
    private static ItemDto dto(NomenclatorItem i) {
        return new ItemDto(i.getId(), i.getNomenclatorId(), i.getParentId(), i.getCode(), i.getName(), i.getSortOrder(), i.getPath(), i.isActive());
    }
}
