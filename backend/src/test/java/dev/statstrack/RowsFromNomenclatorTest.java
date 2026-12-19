package dev.statstrack;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class RowsFromNomenclatorTest {
    @Autowired MockMvc mvc;

    private String post(String token, String url, String body) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url).header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
    }
    private static String id(String json) { return json.replaceAll(".*?\"id\":(\\d+).*", "$1"); }

    @Test
    void rowsAreGeneratedFromATreeNomenclatorKeepingHierarchy() throws Exception {
        String res = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"demo\",\"username\":\"admin\",\"password\":\"admin123\"}")).andReturn().getResponse().getContentAsString();
        String t = "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
        String nom = id(post(t, "/api/nomenclators", "{\"code\":\"PRODUCTS\",\"name\":\"Products\",\"structure\":\"TREE\"}"));
        String parent = id(post(t, "/api/nomenclators/" + nom + "/items", "{\"code\":\"DAIRY\",\"name\":\"Dairy\"}"));
        post(t, "/api/nomenclators/" + nom + "/items", "{\"parentId\":" + parent + ",\"code\":\"MILK_P\",\"name\":\"Milk\"}");
        post(t, "/api/nomenclators/" + nom + "/items", "{\"parentId\":" + parent + ",\"code\":\"CHEESE\",\"name\":\"Cheese\"}");
        String model = id(post(t, "/api/models", "{\"code\":\"SALES\",\"name\":\"Sales\",\"periodicity\":\"M\"}"));
        mvc.perform(put("/api/models/" + model + "/structure").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
            .content("{\"rows\":[],\"columns\":[{\"code\":\"QTY\",\"name\":\"Quantity\"}]}")).andExpect(status().isOk());

        String res2 = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/models/" + model + "/structure/rows-from-nomenclator").header("Authorization", t)
            .contentType(MediaType.APPLICATION_JSON).content("{\"nomenclatorId\":" + nom + ",\"aggregation\":\"SUM\",\"unit\":\"kg\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.rows.length()").value(3))
            .andExpect(jsonPath("$.rows[0].code").value("DAIRY")).andExpect(jsonPath("$.rows[0].parentId").doesNotExist())
            .andExpect(jsonPath("$.rows[1].unit").value("kg"))
            .andExpect(jsonPath("$.columns.length()").value(1)).andReturn().getResponse().getContentAsString();
        tools.jackson.databind.JsonNode root = new tools.jackson.databind.ObjectMapper().readTree(res2);
        org.junit.jupiter.api.Assertions.assertEquals(root.at("/rows/0/id").asLong(), root.at("/rows/1/parentId").asLong());
    }
}
