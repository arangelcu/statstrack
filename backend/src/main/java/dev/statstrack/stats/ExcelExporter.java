package dev.statstrack.stats;

import dev.statstrack.stats.StatsService.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Renders a grid (own entry or consolidated summary) as an .xlsx file. */
public final class ExcelExporter {
    private ExcelExporter() {}

    public static byte[] export(String title, Grid grid) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet(title.length() > 31 ? title.substring(0, 31) : title);
            Font bold = wb.createFont(); bold.setBold(true);
            CellStyle head = wb.createCellStyle(); head.setFont(bold);
            head.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            head.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle num = wb.createCellStyle(); num.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));

            if ("RECORDS".equals(grid.shape())) {
                Row hr = sheet.createRow(0);
                cell(hr, 0, head).setCellValue("Column"); cell(hr, 1, head).setCellValue("Total");
                int rr = 1;
                for (Map.Entry<String, BigDecimal> e : grid.recordTotals().entrySet()) {
                    Row row = sheet.createRow(rr++);
                    String label = e.getKey().equals("__count") ? "Records" : grid.columns().stream().filter(c -> c.code().equals(e.getKey())).map(ColInfo::name).findFirst().orElse(e.getKey());
                    row.createCell(0).setCellValue(label);
                    Cell c = row.createCell(1); c.setCellValue(e.getValue().doubleValue()); c.setCellStyle(num);
                }
                sheet.autoSizeColumn(0); sheet.autoSizeColumn(1);
                wb.write(out);
                return out.toByteArray();
            }
            Row h = sheet.createRow(0);
            String[] fixed = {"Code", "Indicator", "Unit"};
            for (int i = 0; i < fixed.length; i++) cell(h, i, head).setCellValue(fixed[i]);
            for (int j = 0; j < grid.columns().size(); j++) cell(h, fixed.length + j, head).setCellValue(grid.columns().get(j).name());

            int r = 1;
            for (RowInfo ri : grid.rows()) {
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(ri.code());
                row.createCell(1).setCellValue("  ".repeat(ri.level()) + ri.name());
                row.createCell(2).setCellValue(ri.unit() == null ? "" : ri.unit());
                Map<String, BigDecimal> vals = grid.values().getOrDefault(ri.code(), Map.of());
                for (int j = 0; j < grid.columns().size(); j++) {
                    BigDecimal v = vals.get(grid.columns().get(j).code());
                    if (v != null) { Cell c = row.createCell(fixed.length + j); c.setCellValue(v.doubleValue()); c.setCellStyle(num); }
                }
            }
            for (int i = 0; i < fixed.length + grid.columns().size(); i++) sheet.autoSizeColumn(i);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Cell cell(Row row, int i, CellStyle style) { Cell c = row.createCell(i); c.setCellStyle(style); return c; }
}
