package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.dto.AccountSummary;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;
import tr.edu.sakarya.bil002.service.TransactionService;

/**
 * TransactionService beyaz kutu testleri: record(), getDailyWithdrawalTotal() ve TDD ile eklenen summarize().
 */
@SpringBootTest
class TransactionServiceWhiteBoxTest {

    private static final double TOLERANS = 0.001;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Test
    @DisplayName("WB-50 record() hesabın güncel bakiyesini balanceAfter olarak yazar")
    void record_balanceAfterGuncelBakiye() {
        Account hesap = accountService.createAccount("Kayıt", "STANDARD", 321.0);
        Transaction kayit = transactionService.record(hesap, TransactionType.INTEREST, 1.0, "test");
        assertEquals(321.0, kayit.getBalanceAfter(), TOLERANS);
        assertEquals(TransactionStatus.SUCCESS, kayit.getStatus());
    }

    @Test
    @DisplayName("WB-51 getDailyWithdrawalTotal yalnızca SUCCESS WITHDRAWAL toplar (DEPOSIT/TRANSFER hariç)")
    void gunlukToplam_yalnizcaCekimler() {
        String no = accountService.createAccount("Toplam", "STANDARD", 1_000.0).getAccountNumber();
        String hedef = accountService.createAccount("Toplam Hedef", "STANDARD", 0.0).getAccountNumber();
        accountService.deposit(no, 100.0);
        accountService.withdraw(no, 150.0);
        accountService.transfer(no, hedef, 200.0);
        assertEquals(150.0, transactionService.getDailyWithdrawalTotal(no), TOLERANS);
    }

    @Test
    @DisplayName("WB-52 summarize() FAILED kayıtları toplama katmaz ama sayar (status==SUCCESS false dalı)")
    void ozet_failedKayitToplamaGirmez() {
        String no = accountService.createAccount("Özet FAILED", "STANDARD", 0.0).getAccountNumber();
        accountService.deposit(no, 70.0);
        // Uygulama FAILED kaydı üretmediği için (H-12) false dalını repoya doğrudan yazılan veriyle tetikliyoruz.
        transactionRepository.save(new Transaction(no, TransactionType.DEPOSIT, 99_999.0, 70.0,
                "Reddedilen yatırma (test verisi)", TransactionStatus.FAILED));
        AccountSummary ozet = transactionService.summarize(no);
        assertEquals(70.0, ozet.totalDeposited(), TOLERANS);
        assertEquals(0.0, ozet.totalWithdrawn(), TOLERANS);
        assertEquals(2, ozet.transactionCount());
    }
}
