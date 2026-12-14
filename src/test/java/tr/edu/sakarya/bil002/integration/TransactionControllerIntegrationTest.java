package tr.edu.sakarya.bil002.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static tr.edu.sakarya.bil002.integration.ApiTestDestegi.hesapAc;
import static tr.edu.sakarya.bil002.integration.ApiTestDestegi.postBos;
import static tr.edu.sakarya.bil002.integration.ApiTestDestegi.postJson;
import static tr.edu.sakarya.bil002.integration.ApiTestDestegi.tutar;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * TransactionController entegrasyon testleri: POST /api/transactions/transfer ve GET /api/transactions/{no}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class TransactionControllerIntegrationTest {

    private static final String TRANSFER = "/api/transactions/transfer";

    @Autowired
    private MockMvc mockMvc;

    private static String transfer(String kaynak, String hedef, double miktar) {
        return "{\"fromAccount\":\"" + kaynak + "\",\"toAccount\":\"" + hedef + "\",\"amount\":" + miktar + "}";
    }

    @Test
    @DisplayName("API-37 POST /transfer geçerli -> 200 ve başarı mesajı, bakiyeler güncel")
    void transfer_gecerli_200Donmeli() throws Exception {
        String kaynak = hesapAc(mockMvc, "STANDARD", 1000);
        String hedef = hesapAc(mockMvc, "STANDARD", 0);
        postJson(mockMvc, TRANSFER, transfer(kaynak, hedef, 250))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Transfer başarılı"))
                .andExpect(jsonPath("$.fromAccount").value(kaynak))
                .andExpect(jsonPath("$.toAccount").value(hedef))
                .andExpect(jsonPath("$.amount").value(250.0));
        mockMvc.perform(get("/api/accounts/{no}", kaynak)).andExpect(jsonPath("$.balance").value(750.0));
        mockMvc.perform(get("/api/accounts/{no}", hedef)).andExpect(jsonPath("$.balance").value(250.0));
    }

    @Test
    @DisplayName("API-38 POST /transfer eksik alan (toAccount) -> 400")
    void transfer_eksikAlan_400Donmeli() throws Exception {
        String kaynak = hesapAc(mockMvc, "STANDARD", 100);
        postJson(mockMvc, TRANSFER, "{\"fromAccount\":\"" + kaynak + "\",\"amount\":10}")
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("API-39 POST /transfer amount=0 -> 400")
    void transfer_sifirTutar_400Donmeli() throws Exception {
        String kaynak = hesapAc(mockMvc, "STANDARD", 100);
        String hedef = hesapAc(mockMvc, "STANDARD", 0);
        postJson(mockMvc, TRANSFER, transfer(kaynak, hedef, 0)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("API-40 POST /transfer olmayan hedef -> 404")
    void transfer_olmayanHedef_404Donmeli() throws Exception {
        String kaynak = hesapAc(mockMvc, "STANDARD", 100);
        postJson(mockMvc, TRANSFER, transfer(kaynak, "1000000005", 10)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("API-41 POST /transfer kaynak FROZEN -> 409")
    void transfer_kaynakDondurulmus_409Donmeli() throws Exception {
        String kaynak = hesapAc(mockMvc, "STANDARD", 100);
        String hedef = hesapAc(mockMvc, "STANDARD", 0);
        postBos(mockMvc, "/api/accounts/" + kaynak + "/freeze").andExpect(status().isOk());
        postJson(mockMvc, TRANSFER, transfer(kaynak, hedef, 10)).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("API-42 POST /transfer yetersiz bakiye -> 422")
    void transfer_yetersizBakiye_422Donmeli() throws Exception {
        String kaynak = hesapAc(mockMvc, "STANDARD", 100);
        String hedef = hesapAc(mockMvc, "STANDARD", 0);
        postJson(mockMvc, TRANSFER, transfer(kaynak, hedef, 100.01)).andExpect(status().isUnprocessableEntity());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-43 POST /transfer aynı hesap -> 400 olmalı (R-4.4, §7) — H-08")
    void transfer_ayniHesap_400Donmeli() throws Exception {
        // R-4.4 + §7: aynı hesaba transfer geçersiz girdidir (400). Rapor: H-08
        String no = hesapAc(mockMvc, "STANDARD", 1000);
        postJson(mockMvc, TRANSFER, transfer(no, no, 100)).andExpect(status().isBadRequest());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-44 POST /transfer hedef FROZEN -> 409 olmalı (R-4.3) — H-07")
    void transfer_hedefDondurulmus_409Donmeli() throws Exception {
        // R-4.3 + §7: hesaplardan biri ACTIVE değilse 409. Rapor: H-07
        String kaynak = hesapAc(mockMvc, "STANDARD", 100);
        String hedef = hesapAc(mockMvc, "STANDARD", 0);
        postBos(mockMvc, "/api/accounts/" + hedef + "/freeze").andExpect(status().isOk());
        postJson(mockMvc, TRANSFER, transfer(kaynak, hedef, 10)).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("API-45 GET /api/transactions/{no} -> 200, alternatif yol aynı geçmişi döner")
    void gecmis_alternatifYol_200Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postJson(mockMvc, "/api/accounts/" + no + "/deposit", tutar(40)).andExpect(status().isOk());
        mockMvc.perform(get("/api/transactions/{no}", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("DEPOSIT"))
                .andExpect(jsonPath("$[0].accountNumber").value(no));
    }

    @Test
    @DisplayName("API-46 GET /api/transactions/{no} olmayan hesap -> 404")
    void gecmis_olmayanHesap_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/transactions/{no}", "1000000006")).andExpect(status().isNotFound());
    }
}
