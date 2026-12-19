package dev.statstrack;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** End to end: two farms fill the seeded monthly model, the corporation approves and sees the consolidated sums. */
@SpringBootTest
@AutoConfigureMockMvc
class StatsFlowIntegrationTest {
    @Autowired MockMvc mvc;

    private String login(String user) throws Exception {
        String res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"demo\",\"username\":\"" + user + "\",\"password\":\"admin123\"}"))
            .andReturn().getResponse().getContentAsString();
        return "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }
    private String json(String token, String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", token)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }
    private String modelId(String token, String code) throws Exception {
        return json(token, "/api/models").replaceAll(".*?\"id\":(\\d+),\"code\":\"" + code + "\".*", "$1");
    }
    private static String num(String json, String key) { return json.replaceAll(".*?\"" + key + "\":(\\d+).*", "$1"); }

    @Test
    void fillSubmitApproveAndConsolidate() throws Exception {
        String admin = login("admin");
        String corp = login("corp"), north = login("north"), south = login("south");

        String periods = json(admin, "/api/models/" + modelId(admin, "MILK") + "/periods");
        String periodId = num(periods, "id");
        String entities = json(admin, "/api/entities");
        String northId = entities.replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"NORTH\".*", "$1");
        String southId = entities.replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"SOUTH\".*", "$1");
        String rootId = entities.replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"CORP\".*", "$1");

        fill(north, periodId, northId, 1000, 800, 30);
        fill(south, periodId, southId, 500, 600, 20);

        // a reporter cannot fill another entity
        mvc.perform(post("/api/stats/entry/start").param("periodId", periodId).param("entityId", southId).header("Authorization", north))
            .andExpect(status().isForbidden());

        // before approval the corp sees submitted values already (SUBMITTED counts); sums and recomputed percentage
        mvc.perform(get("/api/stats/summary").param("periodId", periodId).param("entityId", rootId).header("Authorization", corp))
            .andExpect(status().isOk()).andExpect(jsonPath("$.contributors").value(2))
            .andExpect(jsonPath("$.values.MILK_L.PLAN").value(1500.0))
            .andExpect(jsonPath("$.values.MILK_L.REAL").value(1400.0))
            .andExpect(jsonPath("$.values.MILK_L.PCT").value(closeTo(93.3333, 0.001)));

        // consolidated Excel export
        byte[] xlsx = mvc.perform(get("/api/stats/export").param("periodId", periodId).param("entityId", rootId).header("Authorization", corp))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        org.junit.jupiter.api.Assertions.assertTrue(xlsx.length > 1000 && xlsx[0] == 'P' && xlsx[1] == 'K');

        // year-to-date columns: open the next month, north reports 100 real / 1000 plan; YTD adds the previous month
        String modelId = modelId(admin, "MILK");
        mvc.perform(post("/api/models/" + modelId + "/periods").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
            .content("{\"label\":\"2026-12\",\"startDate\":\"2026-12-01\",\"endDate\":\"2026-12-31\"}")).andExpect(status().isCreated());
        String decPeriod = json(admin, "/api/models/" + modelId + "/periods").replaceAll(".*?\"id\":(\\d+),[^}]*\"label\":\"2026-12\".*", "$1");
        fill(north, decPeriod, northId, 1000, 100, 30);
        mvc.perform(get("/api/stats/entry").param("periodId", decPeriod).param("entityId", northId).header("Authorization", north))
            .andExpect(jsonPath("$.values.MILK_L.REAL_YTD").value(900.0))      // 800 (Nov) + 100 (Dec)
            .andExpect(jsonPath("$.values.MILK_L.PLAN_YTD").value(2000.0))
            .andExpect(jsonPath("$.values.MILK_L.PCT_YTD").value(45.0));
        // November is unaffected by the later month
        mvc.perform(get("/api/stats/entry").param("periodId", periodId).param("entityId", northId).header("Authorization", north))
            .andExpect(jsonPath("$.values.MILK_L.REAL_YTD").value(800.0));
        // the corporation's consolidated YTD adds both farms across both months
        mvc.perform(get("/api/stats/summary").param("periodId", decPeriod).param("entityId", rootId).header("Authorization", corp))
            .andExpect(jsonPath("$.values.MILK_L.REAL_YTD").value(1500.0));    // 800 + 600 (Nov) + 100 (Dec north only)

        // corp approves the north submission; north cannot approve its own
        String sub = num(json(north, "/api/stats/entry?periodId=" + periodId + "&entityId=" + northId), "submissionId");
        mvc.perform(post("/api/stats/submissions/" + sub + "/approve").header("Authorization", north)).andExpect(status().isForbidden());
        mvc.perform(post("/api/stats/submissions/" + sub + "/approve").header("Authorization", corp))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED")).andExpect(jsonPath("$.editable").value(false));
    }

    private void fill(String token, String periodId, String entityId, int plan, int real, int cows) throws Exception {
        String grid = mvc.perform(post("/api/stats/entry/start").param("periodId", periodId).param("entityId", entityId).header("Authorization", token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.editable").value(true)).andReturn().getResponse().getContentAsString();
        String sub = num(grid, "submissionId");
        long milk = id(grid, "MILK_L"), cowsRow = id(grid, "COWS"), planCol = id(grid, "PLAN"), realCol = id(grid, "REAL");
        String body = "{\"cells\":[{\"rowId\":%d,\"columnId\":%d,\"value\":%d},{\"rowId\":%d,\"columnId\":%d,\"value\":%d},{\"rowId\":%d,\"columnId\":%d,\"value\":%d}]}"
            .formatted(milk, planCol, plan, milk, realCol, real, cowsRow, realCol, cows);
        mvc.perform(put("/api/stats/submissions/" + sub + "/values").header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk()).andExpect(jsonPath("$.values.MILK_L.PCT").exists());
        mvc.perform(post("/api/stats/submissions/" + sub + "/submit").header("Authorization", token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    private static long id(String grid, String code) {
        return Long.parseLong(grid.replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"" + code + "\".*", "$1"));
    }

    @Test
    void recordModelsCountRecordsAndSumNumericColumns() throws Exception {
        String admin = login("admin"), corp = login("corp"), north = login("north"), south = login("south");
        String periodId = num(json(admin, "/api/models/" + modelId(admin, "INCIDENTS") + "/periods"), "id");
        String entities = json(admin, "/api/entities");
        String northId = entities.replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"NORTH\".*", "$1");
        String southId = entities.replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"SOUTH\".*", "$1");
        String rootId = entities.replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"CORP\".*", "$1");

        report(north, periodId, northId, "{\"records\":[{\"values\":{\"WHAT\":\"Pump failure\",\"WHEN\":\"2026-11-03\",\"COST\":\"120.50\"}},{\"values\":{\"WHAT\":\"Fence\",\"COST\":\"80\"}}]}");
        report(south, periodId, southId, "{\"records\":[{\"values\":{\"WHAT\":\"Flood\",\"COST\":\"300\"}}]}");

        mvc.perform(get("/api/stats/summary").param("periodId", periodId).param("entityId", rootId).header("Authorization", corp))
            .andExpect(status().isOk()).andExpect(jsonPath("$.shape").value("RECORDS"))
            .andExpect(jsonPath("$.recordTotals.__count").value(3.0))
            .andExpect(jsonPath("$.recordTotals.COST").value(500.5));
        mvc.perform(get("/api/stats/entry").param("periodId", periodId).param("entityId", northId).header("Authorization", north))
            .andExpect(jsonPath("$.records.length()").value(2))
            .andExpect(jsonPath("$.records[0].values.COST").value("120.5"));
    }

    private void report(String token, String periodId, String entityId, String body) throws Exception {
        String grid = mvc.perform(post("/api/stats/entry/start").param("periodId", periodId).param("entityId", entityId).header("Authorization", token))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String sub = num(grid, "submissionId");
        // values that do not match the column type are rejected
        mvc.perform(put("/api/stats/submissions/" + sub + "/records").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
            .content("{\"records\":[{\"values\":{\"COST\":\"abc\"}}]}")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/stats/submissions/" + sub + "/records").header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk());
        mvc.perform(post("/api/stats/submissions/" + sub + "/submit").header("Authorization", token)).andExpect(status().isOk());
    }
}
