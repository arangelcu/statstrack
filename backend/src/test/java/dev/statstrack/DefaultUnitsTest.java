package dev.statstrack;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Every tenant starts with a UNITS nomenclator, whether it came from the seed or from the tenant-creation endpoint. */
@SpringBootTest
@AutoConfigureMockMvc
class DefaultUnitsTest {
    @Autowired MockMvc mvc;

    private String login(String tenant, String user, String password) throws Exception {
        String res = mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"" + tenant + "\",\"username\":\"" + user + "\",\"password\":\"" + password + "\"}")).andReturn().getResponse().getContentAsString();
        return "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }

    @Test
    void seedAndNewTenantsGetTheUnitsNomenclator() throws Exception {
        String admin = login("demo", "admin", "admin123");
        mvc.perform(MockMvcRequestBuilders.get("/api/nomenclators").header("Authorization", admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.code=='UNITS')]").exists());

        String root = login("system", "superadmin", "admin123");
        mvc.perform(MockMvcRequestBuilders.post("/api/tenants").header("Authorization", root).contentType(MediaType.APPLICATION_JSON)
            .content("{\"code\":\"unitsco\",\"name\":\"Units Co\",\"adminUsername\":\"boss\",\"adminPassword\":\"password123\"}")).andExpect(status().isCreated());
        String unitsco = login("unitsco", "boss", "password123");
        mvc.perform(MockMvcRequestBuilders.get("/api/nomenclators").header("Authorization", unitsco))
            .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.code=='UNITS')]").exists());
    }
}
