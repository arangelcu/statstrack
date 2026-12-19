package dev.statstrack;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.regex.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** A daily model: three days of data roll up into one monthly figure using the row's aggregation rule. */
@SpringBootTest
@AutoConfigureMockMvc
class MonthlyRollupTest {
    @Autowired MockMvc mvc;

    private String login(String user) throws Exception {
        String res = mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"demo\",\"username\":\"" + user + "\",\"password\":\"admin123\"}")).andReturn().getResponse().getContentAsString();
        return "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }
    private String send(String method, String t, String url, String body) throws Exception {
        var rb = switch (method) {
            case "PUT" -> MockMvcRequestBuilders.put(url);
            case "GET" -> MockMvcRequestBuilders.get(url);
            default -> MockMvcRequestBuilders.post(url);
        };
        return mvc.perform(rb.header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content(body == null ? "" : body))
            .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void dailyValuesRollUpIntoTheMonth() throws Exception {
        String admin = login("admin"), north = login("north");
        String model = send("POST", admin, "/api/models", "{\"code\":\"WATER\",\"name\":\"Water\",\"periodicity\":\"D\"}").replaceAll(".*?\"id\":(\\d+).*", "$1");
        send("PUT", admin, "/api/models/" + model + "/structure", "{\"rows\":[{\"code\":\"L\",\"name\":\"Litres\",\"aggregation\":\"SUM\"},{\"code\":\"T\",\"name\":\"Temp\",\"aggregation\":\"AVG\"}],\"columns\":[{\"code\":\"V\",\"name\":\"Value\"}]}");
        send("POST", admin, "/api/models/" + model + "/publish", "{}");
        String northId = send("GET", admin, "/api/entities", null).replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"NORTH\".*", "$1");
        send("POST", admin, "/api/models/" + model + "/assignments", "{\"entityId\":" + northId + ",\"mode\":\"SELF\"}");
        send("POST", admin, "/api/models/" + model + "/periods/generate", "{\"from\":\"2026-10-01\",\"to\":\"2026-10-03\",\"dueDays\":5}");
        Matcher ids = Pattern.compile("\"id\":(\\d+)").matcher(send("GET", admin, "/api/models/" + model + "/periods", null));
        List<String> periods = new java.util.ArrayList<>();
        while (ids.find()) periods.add(ids.group(1));
        int[] litres = {10, 20, 30}, temp = {4, 6, 8};
        for (int i = 0; i < periods.size(); i++) {
            String grid = send("POST", north, "/api/stats/entry/start?periodId=" + periods.get(i) + "&entityId=" + northId, "{}");
            String sub = grid.replaceAll(".*?\"submissionId\":(\\d+).*", "$1");
            Matcher rows = Pattern.compile("\"rows\":\\[\\{\"id\":(\\d+).*?\\},\\{\"id\":(\\d+)").matcher(grid);
            rows.find();
            String col = grid.replaceAll(".*?\"columns\":\\[\\{\"id\":(\\d+).*", "$1");
            send("PUT", north, "/api/stats/submissions/" + sub + "/values", "{\"cells\":[{\"rowId\":" + rows.group(1) + ",\"columnId\":" + col + ",\"value\":" + litres[i % 3] + "},{\"rowId\":" + rows.group(2) + ",\"columnId\":" + col + ",\"value\":" + temp[i % 3] + "}]}");
            send("POST", north, "/api/stats/submissions/" + sub + "/submit", "{}");
        }
        mvc.perform(MockMvcRequestBuilders.get("/api/stats/monthly-summary").param("modelId", model).param("month", "2026-10").param("entityId", northId).header("Authorization", admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.values.L.V").value(60.0)).andExpect(jsonPath("$.values.T.V").value(6.0)).andExpect(jsonPath("$.contributors").value(3));
        mvc.perform(MockMvcRequestBuilders.get("/api/stats/monthly-summary").param("modelId", model).param("month", "bad").param("entityId", northId).header("Authorization", admin))
            .andExpect(status().isBadRequest());
    }
}
