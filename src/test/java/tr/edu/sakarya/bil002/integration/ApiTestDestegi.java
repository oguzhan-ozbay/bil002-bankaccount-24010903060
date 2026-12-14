package tr.edu.sakarya.bil002.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Entegrasyon testleri için ortak HTTP yardımcıları. Her test kendi hesabını API üzerinden açar.
 */
final class ApiTestDestegi {

    private static final ObjectMapper JSON = new ObjectMapper();

    private ApiTestDestegi() {
    }

    static String hesapAc(MockMvc mvc, String tur, double bakiye) throws Exception {
        String govde = mvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"API Test\",\"accountType\":\"" + tur
                                + "\",\"initialBalance\":" + bakiye + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode dugum = JSON.readTree(govde);
        return dugum.get("accountNumber").asText();
    }

    static ResultActions postJson(MockMvc mvc, String yol, String govde) throws Exception {
        return mvc.perform(post(yol).contentType(MediaType.APPLICATION_JSON).content(govde));
    }

    static ResultActions postBos(MockMvc mvc, String yol) throws Exception {
        return mvc.perform(post(yol));
    }

    static String tutar(double miktar) {
        return "{\"amount\":" + miktar + "}";
    }
}
