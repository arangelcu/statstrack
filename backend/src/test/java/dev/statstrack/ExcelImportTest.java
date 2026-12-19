package dev.statstrack;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.io.ByteArrayOutputStream;
import java.util.List;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
class ExcelImportTest {
    @Autowired MockMvc mvc;

    private String login(String user) throws Exception {
        String res = mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"demo\",\"username\":\"" + user + "\",\"password\":\"admin123\"}")).andReturn().getResponse().getContentAsString();
        return "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }
    private String get(String t, String url) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(url).header("Authorization", t)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }
    private static byte[] xlsx(List<List<Object>> rows) throws Exception {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sh = wb.createSheet("data");
            for (int r = 0; r < rows.size(); r++) {
                Row row = sh.createRow(r);
                for (int c = 0; c < rows.get(r).size(); c++) {
                    Object v = rows.get(r).get(c);
                    if (v instanceof Number n) row.createCell(c).setCellValue(n.doubleValue());
                    else if (v != null) row.createCell(c).setCellValue(v.toString());
                }
            }
            wb.write(out);
            return out.toByteArray();
        }
    }
    private MockMultipartFile file(byte[] b) { return new MockMultipartFile("file", "data.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", b); }

    @Test
    void importsNomenclatorItemsEvenWhenChildrenComeFirst() throws Exception {
        String admin = login("admin");
        String res = mvc.perform(MockMvcRequestBuilders.post("/api/nomenclators").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
            .content("{\"code\":\"BREEDS\",\"name\":\"Breeds\",\"structure\":\"TREE\"}")).andReturn().getResponse().getContentAsString();
        String id = res.replaceAll(".*?\"id\":(\\d+).*", "$1");
        byte[] book = xlsx(List.of(List.of("Code", "Name", "Parent code"),
            List.of("HOLSTEIN", "Holstein", "CATTLE"), List.of("CATTLE", "Cattle"), List.of("ORPHAN", "Orphan", "MISSING")));
        mvc.perform(MockMvcRequestBuilders.multipart("/api/nomenclators/" + id + "/import").file(file(book)).header("Authorization", admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.created").value(2)).andExpect(jsonPath("$.skipped.length()").value(1));
        mvc.perform(MockMvcRequestBuilders.get("/api/nomenclators/" + id + "/items").header("Authorization", admin))
            .andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[?(@.code=='HOLSTEIN')].parentId").value(hasSize(1)));
        // running it again updates instead of duplicating
        mvc.perform(MockMvcRequestBuilders.multipart("/api/nomenclators/" + id + "/import").file(file(book)).header("Authorization", admin))
            .andExpect(jsonPath("$.created").value(0)).andExpect(jsonPath("$.updated").value(2));
    }

    @Test
    void importsGridValuesIntoADraftSubmissionAndIgnoresComputedColumns() throws Exception {
        String admin = login("admin"), north = login("north");
        String modelId = get(admin, "/api/models").replaceAll(".*?\"id\":(\\d+),\"code\":\"MILK\".*", "$1");
        String periodId = get(admin, "/api/models/" + modelId + "/periods").replaceAll(".*?\"id\":(\\d+).*", "$1");
        String northId = get(admin, "/api/entities").replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"NORTH\".*", "$1");
        String grid = mvc.perform(MockMvcRequestBuilders.post("/api/stats/entry/start").param("periodId", periodId).param("entityId", northId).header("Authorization", north))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String subId = grid.replaceAll(".*?\"submissionId\":(\\d+).*", "$1");

        byte[] book = xlsx(List.of(List.of("Code", "Indicator", "Unit", "PLAN", "REAL", "PCT"),
            List.of("MILK_L", "Milk", "l", 1200, "1.100,5", 99), List.of("NOPE", "x", "", 1, 1, 1)));
        mvc.perform(MockMvcRequestBuilders.multipart("/api/stats/submissions/" + subId + "/import").file(file(book)).header("Authorization", north))
            .andExpect(status().isOk()).andExpect(jsonPath("$.cells").value(2))
            .andExpect(jsonPath("$.ignored.length()").value(2))
            .andExpect(jsonPath("$.grid.values.MILK_L.PLAN").value(1200.0));
        // someone without write access to that entity cannot import into it
        mvc.perform(MockMvcRequestBuilders.multipart("/api/stats/submissions/" + subId + "/import").file(file(book)).header("Authorization", login("south")))
            .andExpect(status().isForbidden());
    }

    @Test
    void importsRecordsAppendingToExistingOnes() throws Exception {
        String admin = login("admin"), north = login("north");
        String modelId = get(admin, "/api/models").replaceAll(".*?\"id\":(\\d+),\"code\":\"INCIDENTS\".*", "$1");
        String periodId = get(admin, "/api/models/" + modelId + "/periods").replaceAll(".*?\"id\":(\\d+).*", "$1");
        String northId = get(admin, "/api/entities").replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"NORTH\".*", "$1");
        String grid = mvc.perform(MockMvcRequestBuilders.post("/api/stats/entry/start").param("periodId", periodId).param("entityId", northId).header("Authorization", north))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String subId = grid.replaceAll(".*?\"submissionId\":(\\d+).*", "$1");
        byte[] book = xlsx(List.of(List.of("WHAT", "WHEN", "COST", "Mystery"),
            List.of("Broken pump", "2026-11-05", 250.5, "x"), List.of("Fence", "2026-11-07", 90, "y")));
        for (int round = 1; round <= 2; round++)
            mvc.perform(MockMvcRequestBuilders.multipart("/api/stats/submissions/" + subId + "/import").file(file(book)).header("Authorization", north))
                .andExpect(status().isOk()).andExpect(jsonPath("$.cells").value(2)).andExpect(jsonPath("$.ignored.length()").value(1))
                .andExpect(jsonPath("$.grid.records.length()").value(2 * round));
    }
}
