package dev.statstrack;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** A designer builds models without being an administrator; reporters still cannot. */
@SpringBootTest
@AutoConfigureMockMvc
class DesignerRoleTest {
    @Autowired MockMvc mvc;

    private String login(String user) throws Exception {
        String res = mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"demo\",\"username\":\"" + user + "\",\"password\":\"admin123\"}")).andReturn().getResponse().getContentAsString();
        return "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }
    private org.springframework.test.web.servlet.ResultActions post(String t, String url, String body) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(url).header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void designersCreateModelsButAdministrationStaysWithAdmins() throws Exception {
        String designer = login("designer"), north = login("north");
        post(designer, "/api/models", "{\"code\":\"DESIGNED\",\"name\":\"By designer\",\"periodicity\":\"M\"}").andExpect(status().isCreated());
        post(north, "/api/models", "{\"code\":\"NOPE\",\"name\":\"No\",\"periodicity\":\"M\"}").andExpect(status().isForbidden());
        post(designer, "/api/users", "{\"username\":\"x\",\"displayName\":\"X\",\"role\":\"VIEWER\",\"password\":\"password123\"}").andExpect(status().isForbidden());
        post(designer, "/api/nomenclators", "{\"code\":\"DN\",\"name\":\"N\",\"structure\":\"LINEAR\"}").andExpect(status().isCreated());
        post(north, "/api/nomenclators", "{\"code\":\"NN\",\"name\":\"N\",\"structure\":\"LINEAR\"}").andExpect(status().isForbidden());
    }
}
