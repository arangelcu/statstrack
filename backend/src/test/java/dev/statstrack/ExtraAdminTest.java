package dev.statstrack;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** An extra demo administrator configured through the environment can do everything an admin can. */
@SpringBootTest(properties = {"statstrack.seed.extra-admin=tenant", "statstrack.seed.extra-admin-password=tenant"})
@AutoConfigureMockMvc
class ExtraAdminTest {
    @Autowired MockMvc mvc;

    @Test
    void theExtraAdminLogsInAndManagesUsers() throws Exception {
        String res = mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"demo\",\"username\":\"tenant\",\"password\":\"tenant\"}")).andExpect(status().isOk())
            .andExpect(jsonPath("$.user.role").value("ADMIN")).andReturn().getResponse().getContentAsString();
        String token = "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
        mvc.perform(MockMvcRequestBuilders.get("/api/users").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(MockMvcRequestBuilders.post("/api/nomenclators").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
            .content("{\"code\":\"EXTRA\",\"name\":\"Extra\",\"structure\":\"LINEAR\"}")).andExpect(status().isCreated());
    }
}
