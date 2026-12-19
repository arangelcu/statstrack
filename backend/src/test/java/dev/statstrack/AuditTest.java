package dev.statstrack;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
class AuditTest {
    @Autowired MockMvc mvc;

    private String login(String user) throws Exception {
        String res = mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"demo\",\"username\":\"" + user + "\",\"password\":\"admin123\"}")).andReturn().getResponse().getContentAsString();
        return "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }
    private String get(String t, String url) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(url).header("Authorization", t)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void cellChangesAndWritesAreRecordedForAdminsOnly() throws Exception {
        String admin = login("admin"), south = login("south");
        String modelId = get(admin, "/api/models").replaceAll(".*?\"id\":(\\d+),\"code\":\"MILK\".*", "$1");
        String periodId = get(admin, "/api/models/" + modelId + "/periods").replaceAll(".*?\"id\":(\\d+).*", "$1");
        String southId = get(admin, "/api/entities").replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"SOUTH\".*", "$1");
        String grid = mvc.perform(MockMvcRequestBuilders.post("/api/stats/entry/start").param("periodId", periodId).param("entityId", southId).header("Authorization", south))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String subId = grid.replaceAll(".*?\"submissionId\":(\\d+).*", "$1");
        String rowId = grid.replaceAll(".*?\"rows\":\\[\\{\"id\":(\\d+).*", "$1");
        String colId = grid.replaceAll(".*?\"columns\":\\[\\{\"id\":(\\d+).*", "$1");
        String body = "{\"cells\":[{\"rowId\":" + rowId + ",\"columnId\":" + colId + ",\"value\":777}]}";
        mvc.perform(MockMvcRequestBuilders.put("/api/stats/submissions/" + subId + "/values").header("Authorization", south).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        mvc.perform(MockMvcRequestBuilders.put("/api/stats/submissions/" + subId + "/values").header("Authorization", south).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());

        mvc.perform(MockMvcRequestBuilders.get("/api/audit").header("Authorization", admin)).andExpect(status().isOk())
            .andExpect(jsonPath("$.items[?(@.kind=='CELLS' && @.username=='south')].detail").value(hasItem(containsString("∅ → 777"))))
            .andExpect(jsonPath("$.items[?(@.kind=='REQUEST' && @.username=='south' && @.method=='PUT')]").isNotEmpty());
        // saving the same value again did not produce a second cell diff
        mvc.perform(MockMvcRequestBuilders.get("/api/audit").param("username", "south").header("Authorization", admin))
            .andExpect(jsonPath("$.items[?(@.kind=='CELLS' && @.detail =~ /.*777.*/)].length()").value(hasSize(1)));
        mvc.perform(MockMvcRequestBuilders.get("/api/audit").header("Authorization", south)).andExpect(status().isForbidden());
    }
}
