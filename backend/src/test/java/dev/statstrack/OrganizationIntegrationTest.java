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
class OrganizationIntegrationTest {
    @Autowired MockMvc mvc;

    private String token() throws Exception {
        String res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"demo\",\"username\":\"admin\",\"password\":\"admin123\"}"))
            .andReturn().getResponse().getContentAsString();
        return "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }

    private String id(String json) { return json.replaceAll(".*?\"id\":(\\d+).*", "$1"); }

    @Test
    void treeMoveRewritesDescendantPaths() throws Exception {
        String t = token();
        String type = mvc.perform(post("/api/entity-types").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
            .content("{\"code\":\"T1\",\"name\":\"Level\"}")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String typeId = id(type);
        String a = create(t, typeId, null, "A");
        String b = create(t, typeId, null, "B");
        String c = create(t, typeId, a, "C");
        mvc.perform(put("/api/entities/" + a + "/move").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
            .content("{\"parentId\":" + b + "}")).andExpect(status().isOk())
            .andExpect(jsonPath("$.path").value("/" + b + "/" + a + "/")).andExpect(jsonPath("$.level").value(1));
        mvc.perform(get("/api/entities").header("Authorization", t)).andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.code=='C')].path").value("/" + b + "/" + a + "/" + c + "/"))
            .andExpect(jsonPath("$[?(@.code=='C')].level").value(2));
        // cycle: move B under its own descendant
        mvc.perform(put("/api/entities/" + b + "/move").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
            .content("{\"parentId\":" + c + "}")).andExpect(status().isConflict());
    }

    @Test
    void linearNomenclatorRejectsChildren() throws Exception {
        String t = token();
        String n = mvc.perform(post("/api/nomenclators").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
            .content("{\"code\":\"CUSTOMLIST\",\"name\":\"Units\",\"structure\":\"LINEAR\"}")).andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        String nid = id(n);
        String item = mvc.perform(post("/api/nomenclators/" + nid + "/items").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
            .content("{\"code\":\"KG\",\"name\":\"Kilogram\"}")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        mvc.perform(post("/api/nomenclators/" + nid + "/items").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
            .content("{\"parentId\":" + id(item) + ",\"code\":\"G\",\"name\":\"Gram\"}")).andExpect(status().isConflict());
    }

    private String create(String t, String typeId, String parent, String code) throws Exception {
        String body = "{\"typeId\":" + typeId + (parent == null ? "" : ",\"parentId\":" + parent) + ",\"code\":\"" + code + "\",\"name\":\"" + code + "\"}";
        return id(mvc.perform(post("/api/entities").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }
}
