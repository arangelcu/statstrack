package dev.statstrack;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Event models are not calendar bound: a named occurrence is opened by hand and needs no dates. */
@SpringBootTest
@AutoConfigureMockMvc
class EventModelTest {
    @Autowired MockMvc mvc;

    private String login() throws Exception {
        String res = mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"demo\",\"username\":\"admin\",\"password\":\"admin123\"}")).andReturn().getResponse().getContentAsString();
        return "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }
    private org.springframework.test.web.servlet.ResultActions post(String t, String url, String body) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(url).header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void anEventIsOpenedWithJustAName() throws Exception {
        String t = login();
        String model = post(t, "/api/models", "{\"code\":\"CAMPAIGN\",\"name\":\"Vaccination campaign\",\"periodicity\":\"E\"}")
            .andReturn().getResponse().getContentAsString().replaceAll(".*?\"id\":(\\d+).*", "$1");
        mvc.perform(MockMvcRequestBuilders.put("/api/models/" + model + "/structure").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
            .content("{\"rows\":[{\"code\":\"DOSES\",\"name\":\"Doses\",\"aggregation\":\"SUM\"}],\"columns\":[{\"code\":\"N\",\"name\":\"Number\"}]}")).andExpect(status().isOk());
        post(t, "/api/models/" + model + "/publish", "{}").andExpect(status().isOk());
        post(t, "/api/models/" + model + "/periods", "{\"label\":\"Spring 2026\"}").andExpect(status().isCreated());
        post(t, "/api/models/" + model + "/periods", "{\"label\":\"Spring 2026\"}").andExpect(status().isConflict());
        post(t, "/api/models/" + model + "/periods/generate", "{\"from\":\"2026-01-01\",\"to\":\"2026-03-01\"}").andExpect(status().isBadRequest());
    }

    @Test
    void calendarModelsStillNeedDates() throws Exception {
        String t = login();
        String model = post(t, "/api/models", "{\"code\":\"WEEKLY1\",\"name\":\"Weekly\",\"periodicity\":\"M\"}")
            .andReturn().getResponse().getContentAsString().replaceAll(".*?\"id\":(\\d+).*", "$1");
        mvc.perform(MockMvcRequestBuilders.put("/api/models/" + model + "/structure").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
            .content("{\"rows\":[{\"code\":\"A\",\"name\":\"A\",\"aggregation\":\"SUM\"}],\"columns\":[{\"code\":\"N\",\"name\":\"Number\"}]}")).andExpect(status().isOk());
        post(t, "/api/models/" + model + "/publish", "{}").andExpect(status().isOk());
        post(t, "/api/models/" + model + "/periods", "{\"label\":\"X\"}").andExpect(status().isBadRequest());
    }
}
