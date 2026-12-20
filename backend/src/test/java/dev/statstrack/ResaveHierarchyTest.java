package dev.statstrack;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Saving a draft again must work when rows already have parents (children reference their parents). */
@SpringBootTest
@AutoConfigureMockMvc
class ResaveHierarchyTest {
    @Autowired MockMvc mvc;

    @Test
    void draftWithParentRowsCanBeSavedTwice() throws Exception {
        String res = mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"demo\",\"username\":\"admin\",\"password\":\"admin123\"}")).andReturn().getResponse().getContentAsString();
        String t = "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
        String model = mvc.perform(MockMvcRequestBuilders.post("/api/models").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
            .content("{\"code\":\"TREEY\",\"name\":\"Tree\",\"periodicity\":\"M\"}")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = model.replaceAll(".*\"id\":(\\d+).*", "$1");
        String body = "{\"rows\":[{\"code\":\"R1\",\"name\":\"One\",\"unit\":null,\"parentCode\":null,\"aggregation\":\"SUM\"},"
            + "{\"code\":\"R2\",\"name\":\"Two\",\"unit\":null,\"parentCode\":\"R1\",\"aggregation\":\"SUM\"}],"
            + "\"columns\":[{\"code\":\"PLAN\",\"name\":\"Plan\",\"formula\":null,\"accumulateOf\":null,\"accumulateScope\":null,\"dataType\":\"NUMBER\"}]}";
        for (int i = 0; i < 2; i++)
            mvc.perform(MockMvcRequestBuilders.put("/api/models/" + id + "/structure").header("Authorization", t)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
    }
}
