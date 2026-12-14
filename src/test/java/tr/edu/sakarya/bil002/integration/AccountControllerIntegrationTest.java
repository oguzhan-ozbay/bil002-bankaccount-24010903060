package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Entegrasyon testleri: HTTP katmanından veritabanına kadar tüm akış (MockMvc).
 * Beklenen kodlar: docs/API.md ve Gereksinimler §7. Test ID'leri raporun 6. bölümüyle eşleşir.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AccountControllerIntegrationTest {

    private static final String YOK = "1000000004";

    @Autowired
    private MockMvc mockMvc;

    // ===================== POST /api/accounts =====================

    @Test
    @DisplayName("API-01 POST /api/accounts geçerli istek -> 201 ve hesap JSON'u")
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        postJson(mockMvc, "/api/accounts",
                "{\"ownerName\":\"Ayşe Yılmaz\",\"accountType\":\"STANDARD\",\"initialBalance\":1000.0}")
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.accountNumber").value(matchesPattern("[1-9][0-9]{9}")))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.accountType").value("STANDARD"))
                .andExpect(jsonPath("$.balance").value(1000.0));
    }

    @Test
    @DisplayName("API-02 POST /api/accounts geçersiz tür -> 400 ve §7 hata formatı")
    void createAccount_gecersizTur_400Donmeli() throws Exception {
        postJson(mockMvc, "/api/accounts", "{\"ownerName\":\"Ali\",\"accountType\":\"GOLD\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/accounts"));
    }

    @Test
    @DisplayName("API-03 POST /api/accounts bozuk JSON -> 400")
    void createAccount_bozukJson_400Donmeli() throws Exception {
        postJson(mockMvc, "/api/accounts", "{\"ownerName\": \"Ali\", ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("API-04 POST /api/accounts ownerName eksik -> 400")
    void createAccount_eksikAd_400Donmeli() throws Exception {
        postJson(mockMvc, "/api/accounts", "{\"accountType\":\"STANDARD\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-05 POST /api/accounts negatif başlangıç bakiyesi -> 400 olmalı (R-1.4, §7) — H-01")
    void createAccount_negatifBakiye_400Donmeli() throws Exception {
        // R-1.4 + §7: negatif başlangıç bakiyesi 400 döner. Rapor: H-01
        postJson(mockMvc, "/api/accounts",
                "{\"ownerName\":\"Ali\",\"accountType\":\"STANDARD\",\"initialBalance\":-500.0}")
                .andExpect(status().isBadRequest());
    }

    // ===================== GET /api/accounts, GET /api/accounts/{no} =====================

    @Test
    @DisplayName("API-06 GET /api/accounts -> 200 ve yeni hesabı içeren dizi")
    void getAllAccounts_200Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 10);
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[*].accountNumber").value(hasItem(no)));
    }

    @Test
    @DisplayName("API-07 GET /api/accounts/{no} mevcut hesap -> 200 (R-10.1)")
    void getAccount_mevcut_200Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "PREMIUM", 250);
        mockMvc.perform(get("/api/accounts/{no}", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.balance").value(250.0));
    }

    @Test
    @Tag("hata")
    @DisplayName("API-08 GET /api/accounts/{no} olmayan hesap -> 404 olmalı (R-10.2) — H-13")
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        // R-10.2: hesap mevcut değilse 404 Not Found döner. Rapor: H-13
        mockMvc.perform(get("/api/accounts/{no}", YOK))
                .andExpect(status().isNotFound());
    }

    // ===================== POST /deposit =====================

    @Test
    @DisplayName("API-09 POST /deposit aktif hesap -> 200 ve güncel bakiye")
    void deposit_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 1000);
        postJson(mockMvc, "/api/accounts/" + no + "/deposit", tutar(500))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1500.0));
    }

    @Test
    @DisplayName("API-10 POST /deposit amount eksik -> 400")
    void deposit_eksikTutar_400Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postJson(mockMvc, "/api/accounts/" + no + "/deposit", "{}")
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("API-11 POST /deposit olmayan hesap -> 404")
    void deposit_olmayanHesap_404Donmeli() throws Exception {
        postJson(mockMvc, "/api/accounts/" + YOK + "/deposit", tutar(10))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("API-12 POST /deposit FROZEN hesap -> 409")
    void deposit_dondurulmus_409Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postBos(mockMvc, "/api/accounts/" + no + "/freeze").andExpect(status().isOk());
        postJson(mockMvc, "/api/accounts/" + no + "/deposit", tutar(10))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("API-13 POST /deposit limit aşımı (10.000,01) -> 422")
    void deposit_limitAsimi_422Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postJson(mockMvc, "/api/accounts/" + no + "/deposit", tutar(10_000.01))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-14 POST /deposit amount=0 -> 400 olmalı (R-2.2, §7) — H-02")
    void deposit_sifir_400Donmeli() throws Exception {
        // R-2.2 + §7: amount <= 0 geçersiz girdidir. Rapor: H-02
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postJson(mockMvc, "/api/accounts/" + no + "/deposit", tutar(0))
                .andExpect(status().isBadRequest());
    }

    // ===================== POST /withdraw =====================

    @Test
    @DisplayName("API-15 POST /withdraw geçerli -> 200")
    void withdraw_gecerli_200Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 1000);
        postJson(mockMvc, "/api/accounts/" + no + "/withdraw", tutar(200))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(800.0));
    }

    @Test
    @DisplayName("API-16 POST /withdraw yetersiz bakiye -> 422")
    void withdraw_yetersiz_422Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 100);
        postJson(mockMvc, "/api/accounts/" + no + "/withdraw", tutar(200))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("API-17 POST /withdraw negatif tutar -> 400")
    void withdraw_negatif_400Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 100);
        postJson(mockMvc, "/api/accounts/" + no + "/withdraw", tutar(-1))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("API-18 POST /withdraw olmayan hesap -> 404")
    void withdraw_olmayanHesap_404Donmeli() throws Exception {
        postJson(mockMvc, "/api/accounts/" + YOK + "/withdraw", tutar(10))
                .andExpect(status().isNotFound());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-19 POST /withdraw FROZEN hesap -> 409 olmalı (R-3.3) — H-03")
    void withdraw_dondurulmus_409Donmeli() throws Exception {
        // R-3.3 + §7: FROZEN hesapta işlem 409 döner. Rapor: H-03
        String no = hesapAc(mockMvc, "STANDARD", 500);
        postBos(mockMvc, "/api/accounts/" + no + "/freeze").andExpect(status().isOk());
        postJson(mockMvc, "/api/accounts/" + no + "/withdraw", tutar(100))
                .andExpect(status().isConflict());
    }

    // ===================== POST /freeze, /unfreeze, /close =====================

    @Test
    @DisplayName("API-20 POST /freeze aktif hesap -> 200, status FROZEN")
    void freeze_aktif_200Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postBos(mockMvc, "/api/accounts/" + no + "/freeze")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"));
    }

    @Test
    @DisplayName("API-21 POST /freeze kapalı hesap -> 409")
    void freeze_kapali_409Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postBos(mockMvc, "/api/accounts/" + no + "/close").andExpect(status().isOk());
        postBos(mockMvc, "/api/accounts/" + no + "/freeze").andExpect(status().isConflict());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-22 POST /freeze zaten FROZEN -> 409 olmalı (R-5.1) — H-09")
    void freeze_zatenDondurulmus_409Donmeli() throws Exception {
        // R-5.1 + API.md: "409 (hesap ACTIVE değil)". Rapor: H-09
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postBos(mockMvc, "/api/accounts/" + no + "/freeze").andExpect(status().isOk());
        postBos(mockMvc, "/api/accounts/" + no + "/freeze").andExpect(status().isConflict());
    }

    @Test
    @DisplayName("API-23 POST /freeze olmayan hesap -> 404")
    void freeze_olmayan_404Donmeli() throws Exception {
        postBos(mockMvc, "/api/accounts/" + YOK + "/freeze").andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("API-24 POST /unfreeze FROZEN hesap -> 200, status ACTIVE")
    void unfreeze_dondurulmus_200Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postBos(mockMvc, "/api/accounts/" + no + "/freeze").andExpect(status().isOk());
        postBos(mockMvc, "/api/accounts/" + no + "/unfreeze")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("API-25 POST /unfreeze ACTIVE hesap -> 409")
    void unfreeze_aktif_409Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postBos(mockMvc, "/api/accounts/" + no + "/unfreeze").andExpect(status().isConflict());
    }

    @Test
    @DisplayName("API-26 POST /unfreeze olmayan hesap -> 404")
    void unfreeze_olmayan_404Donmeli() throws Exception {
        postBos(mockMvc, "/api/accounts/" + YOK + "/unfreeze").andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("API-27 POST /close sıfır bakiye -> 200, status CLOSED")
    void close_sifirBakiye_200Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postBos(mockMvc, "/api/accounts/" + no + "/close")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    @DisplayName("API-28 POST /close zaten kapalı -> 409")
    void close_zatenKapali_409Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postBos(mockMvc, "/api/accounts/" + no + "/close").andExpect(status().isOk());
        postBos(mockMvc, "/api/accounts/" + no + "/close").andExpect(status().isConflict());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-29 POST /close bakiyeli hesap -> 409 olmalı (R-7.2) — H-10")
    void close_bakiyeli_409Donmeli() throws Exception {
        // R-7.2 + §7: bakiyesi olan hesabı kapatma 409 döner. Rapor: H-10
        String no = hesapAc(mockMvc, "STANDARD", 750);
        postBos(mockMvc, "/api/accounts/" + no + "/close").andExpect(status().isConflict());
        mockMvc.perform(get("/api/accounts/{no}", no)).andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("API-30 POST /close olmayan hesap -> 404")
    void close_olmayan_404Donmeli() throws Exception {
        postBos(mockMvc, "/api/accounts/" + YOK + "/close").andExpect(status().isNotFound());
    }

    // ===================== POST /interest =====================

    @Test
    @DisplayName("API-31 POST /interest STANDARD 12.000 -> 200, bakiye 12.030")
    void interest_gecerli_200Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 12_000);
        postBos(mockMvc, "/api/accounts/" + no + "/interest")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(12_030.0));
    }

    @Test
    @DisplayName("API-32 POST /interest FROZEN hesap -> 409")
    void interest_dondurulmus_409Donmeli() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 1000);
        postBos(mockMvc, "/api/accounts/" + no + "/freeze").andExpect(status().isOk());
        postBos(mockMvc, "/api/accounts/" + no + "/interest").andExpect(status().isConflict());
    }

    @Test
    @DisplayName("API-33 POST /interest olmayan hesap -> 404")
    void interest_olmayan_404Donmeli() throws Exception {
        postBos(mockMvc, "/api/accounts/" + YOK + "/interest").andExpect(status().isNotFound());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-34 POST /interest PREMIUM 1.000 -> bakiye 1.004,17 olmalı (R-8.3) — H-11")
    void interest_kurusHassasiyeti() throws Exception {
        // R-8.3 örnek tablo. Rapor: H-11
        String no = hesapAc(mockMvc, "PREMIUM", 1000);
        postBos(mockMvc, "/api/accounts/" + no + "/interest")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1004.17));
    }

    // ===================== GET /transactions =====================

    @Test
    @DisplayName("API-35 GET /api/accounts/{no}/transactions -> 200, en yeni işlem önce")
    void transactions_200_sirali() throws Exception {
        String no = hesapAc(mockMvc, "STANDARD", 0);
        postJson(mockMvc, "/api/accounts/" + no + "/deposit", tutar(500)).andExpect(status().isOk());
        postJson(mockMvc, "/api/accounts/" + no + "/withdraw", tutar(200)).andExpect(status().isOk());
        mockMvc.perform(get("/api/accounts/{no}/transactions", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[0].balanceAfter").value(300.0))
                .andExpect(jsonPath("$[1].type").value("DEPOSIT"));
    }

    @Test
    @DisplayName("API-36 GET /api/accounts/{no}/transactions olmayan hesap -> 404")
    void transactions_olmayan_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/accounts/{no}/transactions", YOK)).andExpect(status().isNotFound());
    }
}
