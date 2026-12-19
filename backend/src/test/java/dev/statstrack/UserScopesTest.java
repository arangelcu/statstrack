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

/** Per-entity roles: admins manage users and scopes, scopes decide who reads, fills and reviews. */
@SpringBootTest
@AutoConfigureMockMvc
class UserScopesTest {
    @Autowired MockMvc mvc;

    private String login(String tenant, String user, String pass) throws Exception {
        String res = mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"" + tenant + "\",\"username\":\"" + user + "\",\"password\":\"" + pass + "\"}"))
            .andReturn().getResponse().getContentAsString();
        return "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }
    private String get(String t, String url) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(url).header("Authorization", t)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }
    private org.springframework.test.web.servlet.ResultActions post(String t, String url, String body) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(url).header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void scopesDecideWhatAUserCanDo() throws Exception {
        String admin = login("demo", "admin", "admin123");
        String entities = get(admin, "/api/entities");
        String northId = entities.replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"NORTH\".*", "$1");
        String southId = entities.replaceAll(".*?\"id\":(\\d+),[^}]*\"code\":\"SOUTH\".*", "$1");
        String periodId = get(admin, "/api/models").replaceAll(".*?\"id\":(\\d+),\"code\":\"MILK\".*", "$1");
        periodId = get(admin, "/api/models/" + periodId + "/periods").replaceAll(".*?\"id\":(\\d+).*", "$1");

        // a viewer limited to north cannot read south, and cannot fill anything
        post(admin, "/api/users", "{\"username\":\"viewer-n\",\"displayName\":\"Viewer N\",\"role\":\"VIEWER\",\"password\":\"password123\","
            + "\"scopes\":[{\"entityId\":" + northId + ",\"scopeRole\":\"VIEWER\",\"includeDescendants\":true}]}").andExpect(status().isCreated());
        String viewer = login("demo", "viewer-n", "password123");
        mvc.perform(MockMvcRequestBuilders.get("/api/stats/entry").param("periodId", periodId).param("entityId", northId).header("Authorization", viewer))
            .andExpect(status().isOk());
        mvc.perform(MockMvcRequestBuilders.get("/api/stats/entry").param("periodId", periodId).param("entityId", southId).header("Authorization", viewer))
            .andExpect(status().isForbidden());
        mvc.perform(MockMvcRequestBuilders.post("/api/stats/entry/start").param("periodId", periodId).param("entityId", northId).header("Authorization", viewer))
            .andExpect(status().isForbidden());

        // regular users cannot manage users; admins cannot create superadmins
        mvc.perform(MockMvcRequestBuilders.get("/api/users").header("Authorization", viewer)).andExpect(status().isForbidden());
        post(admin, "/api/users", "{\"username\":\"boss\",\"displayName\":\"Boss\",\"role\":\"SUPERADMIN\",\"password\":\"password123\"}").andExpect(status().isForbidden());
        mvc.perform(MockMvcRequestBuilders.get("/api/users").header("Authorization", admin)).andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.username=='north')].scopes.length()").value(hasItem(2)));
    }

    @Test
    void superadminCreatesAnIsolatedTenant() throws Exception {
        String sup = login("system", "superadmin", "admin123");
        post(sup, "/api/tenants", "{\"code\":\"acme\",\"name\":\"Acme\",\"adminUsername\":\"boss\",\"adminPassword\":\"password123\"}").andExpect(status().isCreated());
        String boss = login("acme", "boss", "password123");
        mvc.perform(MockMvcRequestBuilders.get("/api/entities").header("Authorization", boss)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        post(sup, "/api/tenants", "{\"code\":\"acme\",\"name\":\"Dup\",\"adminUsername\":\"x1\",\"adminPassword\":\"password123\"}").andExpect(status().isConflict());
    }
}
