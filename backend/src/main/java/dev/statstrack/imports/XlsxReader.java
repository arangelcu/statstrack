package dev.statstrack.imports;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.ss.usermodel.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Reads the first sheet of an .xlsx file into rows of trimmed text, so importers stay format-agnostic. */
public final class XlsxReader {
    private XlsxReader() {}

    public static List<List<String>> read(byte[] bytes) {
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter fmt = new DataFormatter();
            List<List<String>> out = new ArrayList<>();
            int width = 0;
            for (Row row : sheet) {
                List<String> cells = new ArrayList<>();
                for (int c = 0; c < row.getLastCellNum(); c++) {
                    Cell cell = row.getCell(c);
                    cells.add(cell == null ? "" : text(cell, fmt));
                }
                width = Math.max(width, cells.size());
                out.add(cells);
            }
            return out;
        } catch (IOException | RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "import.invalidFile");
        }
    }

    private static String text(Cell cell, DataFormatter fmt) {
        if (cell.getCellType() == CellType.NUMERIC && !DateUtil.isCellDateFormatted(cell)) {
            return BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return cell.getLocalDateTimeCellValue().toLocalDate().toString(); // dates always travel as ISO yyyy-MM-dd
        }
        return fmt.formatCellValue(cell).trim();
    }

    /** Parses "1 234,5", "1234.5" or "12" into a number; null when blank, throws when not numeric. */
    public static BigDecimal number(String s) {
        if (s == null || s.isBlank()) return null;
        String t = s.trim().replace(" ", "").replace("\u00a0", "");
        if (t.contains(",") && !t.contains(".")) t = t.replace(',', '.');
        else if (t.contains(",") && t.contains(".")) t = t.replace(",", "");
        try { return new BigDecimal(t); }
        catch (NumberFormatException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "import.badNumber"); }
    }
}
