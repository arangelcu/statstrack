package dev.statstrack;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** The UI translates error keys, so they must reach the client in the `message` field. */
@SpringBootTest
@AutoConfigureMockMvc
class ErrorKeyTest {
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
    void conflictsCarryTheirKey() throws Exception {
        String admin = login();
        post(admin, "/api/models", "{\"code\":\"KEYED\",\"name\":\"Keyed\",\"periodicity\":\"M\"}").andExpect(status().isCreated());
        post(admin, "/api/models", "{\"code\":\"KEYED\",\"name\":\"Again\",\"periodicity\":\"M\"}")
            .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("code.duplicate"));
    }

    @Test
    void validationFailuresNameTheFields() throws Exception {
        post(login(), "/api/models", "{\"code\":\"\",\"name\":\"\"}")
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("validation.failed"))
            .andExpect(jsonPath("$.fields").isArray());
    }
}
