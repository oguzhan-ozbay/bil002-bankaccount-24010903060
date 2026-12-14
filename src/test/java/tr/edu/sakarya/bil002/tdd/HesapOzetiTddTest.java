package tr.edu.sakarya.bil002.tdd;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.service.AccountService;

/**
 * TDD (Kırmızı -> Yeşil -> Yeniden Düzenleme) ile eklenen yeni özellik:
 * GET /api/accounts/{accountNumber}/summary
 *
 * <p>Özelliğin tanımı (bu testler özelliğin şartnamesidir):
 * totalDeposited  = hesabın başarılı (SUCCESS) DEPOSIT işlemlerinin tutar toplamı,
 * totalWithdrawn  = hesabın başarılı (SUCCESS) WITHDRAWAL işlemlerinin tutar toplamı,
 * transactionCount = hesabın işlem geçmişindeki toplam kayıt sayısı (tüm tipler),
 * hesap yoksa 404 Not Found (R-2.1/R-9.1 ile tutarlı).
 */
@SpringBootTest
@AutoConfigureMockMvc
class HesapOzetiTddTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    @Test
    @DisplayName("TDD-01 İşlemsiz hesabın özeti sıfırdır")
    void ozet_islemsizHesap_sifirlarDoner() throws Exception {
        String no = accountService.createAccount("Özet Bir", "STANDARD", 1_000.0).getAccountNumber();

        mockMvc.perform(get("/api/accounts/{no}/summary", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.totalDeposited").value(0.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(0));
    }

    @Test
    @DisplayName("TDD-02 Yatırma ve çekimler ayrı ayrı toplanır")
    void ozet_yatirmaVeCekim_toplanir() throws Exception {
        String no = accountService.createAccount("Özet İki", "STANDARD", 0.0).getAccountNumber();
        accountService.deposit(no, 500.0);
        accountService.deposit(no, 300.0);
        accountService.withdraw(no, 200.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(800.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(200.0))
                .andExpect(jsonPath("$.transactionCount").value(3));
    }

    @Test
    @DisplayName("TDD-03 Transfer ve faiz toplamlara girmez ama işlem sayısına girer")
    void ozet_transferVeFaiz_toplamlaraGirmez() throws Exception {
        String no = accountService.createAccount("Özet Üç", "STANDARD", 12_000.0).getAccountNumber();
        String diger = accountService.createAccount("Özet Hedef", "STANDARD", 0.0).getAccountNumber();
        accountService.transfer(no, diger, 1_000.0);
        accountService.calculateInterest(no);

        mockMvc.perform(get("/api/accounts/{no}/summary", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(0.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(2));
    }

    @Test
    @DisplayName("TDD-04 Olmayan hesabın özeti 404 döner")
    void ozet_olmayanHesap_404() throws Exception {
        mockMvc.perform(get("/api/accounts/{no}/summary", "1000000009"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
