package dev.statstrack;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
class ProfileTest {
    @Autowired MockMvc mvc;

    private String login(String user, String pass) throws Exception {
        String res = mvc.perform(MockMvcRequestBuilders.post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"tenant\":\"demo\",\"username\":\"" + user + "\",\"password\":\"" + pass + "\"}")).andReturn().getResponse().getContentAsString();
        return "Bearer " + res.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }
    private org.springframework.test.web.servlet.ResultActions put(String t, String body) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.put("/api/auth/me").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void usersEditTheirOwnProfileAndPassword() throws Exception {
        String t = login("south", "admin123");
        put(t, "{\"displayName\":\"South Farm Manager\",\"locale\":\"en\"}").andExpect(status().isOk())
            .andExpect(jsonPath("$.displayName").value("South Farm Manager")).andExpect(jsonPath("$.locale").value("en"));
        put(t, "{\"displayName\":\"South Farm Manager\",\"currentPassword\":\"nope\",\"newPassword\":\"newpass123\"}").andExpect(status().isConflict());
        put(t, "{\"displayName\":\"South Farm Manager\",\"currentPassword\":\"admin123\",\"newPassword\":\"newpass123\"}").andExpect(status().isOk());
        login("south", "newpass123");
        mvc.perform(MockMvcRequestBuilders.get("/api/auth/me").header("Authorization", login("south", "newpass123"))).andExpect(status().isOk());
        put(login("south", "newpass123"), "{\"displayName\":\"South\",\"currentPassword\":\"newpass123\",\"newPassword\":\"admin123x\"}").andExpect(status().isOk());
        put(login("south", "admin123x"), "{\"displayName\":\"South\",\"currentPassword\":\"admin123x\",\"newPassword\":\"admin123\"}").andExpect(status().isOk());
    }
}
