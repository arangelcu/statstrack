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

    private static final String WRITE = "hasAnyRole('ADMIN','SUPERADMIN','DESIGNER')";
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

    public record ImportResult(int created, int updated, List<String> skipped) {}

    /** Imports items from an .xlsx whose first sheet has the columns code, name and (optional) parent code. */
    @PostMapping("/{id}/import") @PreAuthorize(WRITE) @Transactional
    public ImportResult importItems(@PathVariable Long id, @RequestParam("file") org.springframework.web.multipart.MultipartFile file) throws java.io.IOException {
        Nomenclator n = find(id);
        List<List<String>> sheet = dev.statstrack.imports.XlsxReader.read(file.getBytes());
        if (sheet.size() < 2) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "import.empty");
        java.util.Map<String, Integer> col = new java.util.HashMap<>();
        for (int i = 0; i < sheet.get(0).size(); i++) col.put(sheet.get(0).get(i).toLowerCase().replaceAll("[\\s_]", ""), i);
        Integer cCode = pick(col, "code", "codigo", "código"), cName = pick(col, "name", "nombre"), cParent = pick(col, "parentcode", "padre", "parent", "códigopadre", "codigopadre");
        if (cCode == null || cName == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "import.missingColumns");
        if (cParent != null && n.getStructure() == Structure.LINEAR) throw conflict("nomenclator.linear");

        java.util.Map<String, NomenclatorItem> byCode = new java.util.HashMap<>();
        for (NomenclatorItem it : items.findByNomenclatorIdOrderBySortOrderAscCodeAsc(id)) byCode.put(it.getCode(), it);
        java.util.List<String[]> pending = new java.util.ArrayList<>();
        for (int r = 1; r < sheet.size(); r++) {
            List<String> row = sheet.get(r);
            String code = cell(row, cCode), name = cell(row, cName), parent = cParent == null ? "" : cell(row, cParent);
            if (code.isEmpty() && name.isEmpty()) continue;
            pending.add(new String[] {code, name, parent, String.valueOf(r + 1)});
        }
        int created = 0, updated = 0;
        List<String> skipped = new java.util.ArrayList<>();
        // several passes so a child may appear before its parent in the file
        boolean progress = true;
        while (!pending.isEmpty() && progress) {
            progress = false;
            for (java.util.Iterator<String[]> iter = pending.iterator(); iter.hasNext();) {
                String[] p = iter.next();
                if (p[0].isEmpty() || p[1].isEmpty()) { skipped.add("row " + p[3] + ": code/name"); iter.remove(); progress = true; continue; }
                NomenclatorItem parent = p[2].isEmpty() ? null : byCode.get(p[2]);
                if (!p[2].isEmpty() && parent == null) continue;
                NomenclatorItem existing = byCode.get(p[0]);
                if (existing != null) { existing.setName(p[1]); updated++; }
                else {
                    NomenclatorItem it = items.save(new NomenclatorItem(id, parent == null ? null : parent.getId(), p[0], p[1], 0));
                    it.setPath((parent == null ? "/" : parent.getPath()) + it.getId() + "/");
                    byCode.put(p[0], it); created++;
                }
                iter.remove(); progress = true;
            }
        }
        for (String[] p : pending) skipped.add("row " + p[3] + ": parent " + p[2]);
        return new ImportResult(created, updated, skipped);
    }

    private static Integer pick(java.util.Map<String, Integer> cols, String... names) {
        for (String n : names) if (cols.containsKey(n)) return cols.get(n);
        return null;
    }
    private static String cell(List<String> row, int i) { return i < row.size() ? row.get(i).trim() : ""; }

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
