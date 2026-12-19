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
    private static String num(String json, String key) { return json.replaceAll(".*?\"" + key + "\":(\\d+).*", "$1"); }

    @Test
    void fillSubmitApproveAndConsolidate() throws Exception {
        String admin = login("admin");
        String corp = login("corp"), north = login("north"), south = login("south");

        String periods = json(admin, "/api/models/" + num(json(admin, "/api/models"), "id") + "/periods");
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
}
