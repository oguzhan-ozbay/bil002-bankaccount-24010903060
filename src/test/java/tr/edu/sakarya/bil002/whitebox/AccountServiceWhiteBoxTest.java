package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Beyaz kutu testleri: AccountService kaynak kodundaki her if / else dalı ve her koşul için yazılmıştır.
 * Test ID'leri (WB-xx) raporun 3. bölümündeki dal tablosuyla eşleşir.
 *
 * <p>Dal kimlikleri "metot:satır-koşulu" biçimindedir, ör. deposit[amount==null] ya da
 * checkDailyWithdrawalLimit[PREMIUM, total>=limit].
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceWhiteBoxTest {

    private static final double TOLERANS = 0.001;

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionRepository transactionRepository;

    private String standart(double bakiye) {
        return accountService.createAccount("Beyaz Kutu", "STANDARD", bakiye).getAccountNumber();
    }

    private String premium(double bakiye) {
        return accountService.createAccount("Beyaz Kutu", "PREMIUM", bakiye).getAccountNumber();
    }

    private double bakiye(String no) {
        return accountService.getAccount(no).getBalance();
    }

    // ===================== createAccount =====================

    @Test
    @DisplayName("WB-01 createAccount[ownerName==null] -> true dalı")
    void createAccount_adNull() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(null, "STANDARD", 0.0));
    }

    @Test
    @DisplayName("WB-02 createAccount[ownerName.isBlank()] -> true dalı")
    void createAccount_adBosluk() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("  ", "STANDARD", 0.0));
    }

    @Test
    @DisplayName("WB-03 createAccount[tür ne STANDARD ne PREMIUM] -> true dalı")
    void createAccount_gecersizTur() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "VIP", 0.0));
    }

    @Test
    @DisplayName("WB-04 createAccount[PREMIUM, initialBalance==null] -> 0.0 dalı, ad kırpılır")
    void createAccount_premiumNullBakiye() {
        Account hesap = accountService.createAccount("  Ayşe  ", "PREMIUM", null);
        assertEquals(0.0, hesap.getBalance(), TOLERANS);
        assertEquals("Ayşe", hesap.getOwnerName());
    }

    @Test
    @DisplayName("WB-05 createAccount[STANDARD, initialBalance!=null] -> verilen bakiye dalı")
    void createAccount_standartBakiyeli() {
        Account hesap = accountService.createAccount("Ali", "STANDARD", 123.45);
        assertEquals(123.45, hesap.getBalance(), TOLERANS);
        assertEquals(AccountStatus.ACTIVE, hesap.getStatus());
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-06 generateAccountNumber çakışma kontrolü yok: aynı numara iki hesaba verilmemeli (R-1.5) — H-14")
    void createAccount_numaraCakismasi_ikinciHesapAyniNumarayiAlmamali() {
        // R-1.5: hiçbir koşulda iki hesap aynı numarayı almamalıdır. Rapor: H-14
        // Beyaz kutu: generateAccountNumber() rastgele üretip benzersizliği kontrol etmiyor, sütunda unique
        // kısıtı da yok. Rastgele üreteci sabit değer döndüren bir üreteçle değiştirerek çakışmayı zorluyoruz.
        Object hedef = AopTestUtils.getTargetObject(accountService);
        Random orijinal = (Random) ReflectionTestUtils.getField(hedef, "random");
        Random sabit = new Random() {
            @Override
            public long nextLong(long bound) {
                return 876_543_210L;
            }
        };
        try {
            ReflectionTestUtils.setField(hedef, "random", sabit);
            String ilk = accountService.createAccount("Çakışma 1", "STANDARD", 0.0).getAccountNumber();
            String ikinci = assertDoesNotThrow(
                    () -> accountService.createAccount("Çakışma 2", "STANDARD", 0.0).getAccountNumber());
            assertNotEquals(ilk, ikinci, "İki farklı hesap aynı hesap numarasını aldı");
        } finally {
            ReflectionTestUtils.setField(hedef, "random", orijinal);
        }
    }

    // ===================== getAccount / findAccount / getAllAccounts =====================

    @Test
    @DisplayName("WB-07 getAccount[orElseThrow] -> bulunamadı dalı; findAccount boş Optional")
    void getAccount_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.getAccount("1000000001"));
        assertTrue(accountService.findAccount("1000000001").isEmpty());
    }

    @Test
    @DisplayName("WB-08 getAllAccounts yeni açılan hesabı içerir")
    void getAllAccounts_yeniHesapListede() {
        String no = standart(1);
        assertTrue(accountService.getAllAccounts().stream().anyMatch(a -> a.getAccountNumber().equals(no)));
    }

    // ===================== deposit =====================

    @Test
    @DisplayName("WB-09 deposit[amount==null] -> true dalı")
    void deposit_nullTutar() {
        String no = standart(0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, null));
    }

    @Test
    @DisplayName("WB-10 deposit[amount<0] -> true dalı")
    void deposit_negatifTutar() {
        String no = standart(0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, -1.0));
    }

    @Test
    @DisplayName("WB-11 deposit[requireActive: status!=ACTIVE] -> true dalı")
    void deposit_aktifDegil() {
        String no = standart(0);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(no, 1.0));
    }

    @Test
    @DisplayName("WB-12 checkDepositLimit[STANDARD, amount>limit] -> true dalı")
    void deposit_standartLimitAsimi() {
        String no = standart(0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(no, 10_000.5));
    }

    @Test
    @DisplayName("WB-13 checkDepositLimit[PREMIUM, amount<=limit] -> false dalı, işlem kaydı SUCCESS")
    void deposit_premiumLimitAltinda() {
        String no = premium(0);
        accountService.deposit(no, 40_000.0);
        assertEquals(40_000.0, bakiye(no), TOLERANS);
        Transaction kayit = accountService.getTransactionHistory(no).get(0);
        assertEquals(TransactionType.DEPOSIT, kayit.getType());
        assertEquals(TransactionStatus.SUCCESS, kayit.getStatus());
        assertEquals(40_000.0, kayit.getBalanceAfter(), TOLERANS);
    }

    @Test
    @DisplayName("WB-14 checkDepositLimit[PREMIUM, amount>limit] -> true dalı")
    void deposit_premiumLimitAsimi() {
        String no = premium(0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(no, 60_000.0));
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-15 deposit[amount<0] koşulu 0'ı geçirir: 0 reddedilmeli (R-2.2) — H-02")
    void deposit_sifir_kosulHatasi() {
        // Kodda koşul "amount < 0"; R-2.2 "amount <= 0" istiyor. Rapor: H-02
        String no = standart(10);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, 0.0));
    }

    // ===================== withdraw =====================

    @Test
    @DisplayName("WB-16 withdraw[amount==null] -> true dalı")
    void withdraw_nullTutar() {
        String no = standart(100);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(no, null));
    }

    @Test
    @DisplayName("WB-17 withdraw[amount<=0] -> true dalı")
    void withdraw_sifirTutar() {
        String no = standart(100);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(no, 0.0));
    }

    @Test
    @DisplayName("WB-18 ensureSufficientBalance[amount>=balance] -> true dalı")
    void withdraw_yetersizBakiye() {
        String no = standart(100);
        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw(no, 150.0));
    }

    @Test
    @DisplayName("WB-19 checkDailyWithdrawalLimit[STANDARD, total>limit] -> true dalı")
    void withdraw_gunlukLimitKontrol_standart() {
        String no = standart(9_000);
        accountService.withdraw(no, 4_000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 1_500.0));
        assertEquals(5_000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("WB-20 checkDailyWithdrawalLimit[STANDARD, total<=limit] -> false dalı, kayıt SUCCESS")
    void withdraw_standartLimitAltinda() {
        String no = standart(1_000);
        accountService.withdraw(no, 400.0);
        assertEquals(600.0, bakiye(no), TOLERANS);
        Transaction kayit = accountService.getTransactionHistory(no).get(0);
        assertEquals(TransactionType.WITHDRAWAL, kayit.getType());
        assertEquals(600.0, kayit.getBalanceAfter(), TOLERANS);
    }

    @Test
    @DisplayName("WB-21 checkDailyWithdrawalLimit[PREMIUM, total>=limit] -> true dalı")
    void withdraw_gunlukLimitKontrol_premium() {
        String no = premium(40_000);
        accountService.withdraw(no, 19_000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 2_000.0));
        assertEquals(21_000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("WB-22 checkDailyWithdrawalLimit[PREMIUM, total<limit] -> false dalı")
    void withdraw_premiumLimitAltinda() {
        String no = premium(40_000);
        accountService.withdraw(no, 19_999.99);
        assertEquals(20_000.01, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-23 PREMIUM koşulu '>=' kullanıyor: toplam tam 20.000 kabul edilmeli (§3) — H-05")
    void withdraw_premiumEsitlikDali() {
        // §3: (bugünkü toplam + yeni) <= limit kabul edilir. Kod PREMIUM için ">=" ile reddediyor. Rapor: H-05
        String no = premium(40_000);
        assertDoesNotThrow(() -> accountService.withdraw(no, 20_000.0));
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-24 ensureSufficientBalance '>=' kullanıyor: bakiyenin tamamı çekilebilmeli (R-3.4) — H-04")
    void withdraw_tamBakiye_esitlikDali() {
        // R-3.4: amount == bakiye kabul edilir. Kod "amount >= balance" ile reddediyor. Rapor: H-04
        String no = standart(250);
        assertDoesNotThrow(() -> accountService.withdraw(no, 250.0));
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-25 withdraw requireActive çağırmıyor: FROZEN hesaptan çekim reddedilmeli (R-3.3) — H-03")
    void withdraw_durumKontroluYok() {
        // deposit() requireActive() çağırıyor, withdraw() çağırmıyor. Rapor: H-03
        String no = standart(500);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.withdraw(no, 100.0));
        assertEquals(500.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-26 Günlük limit dünkü çekimleri de topluyor: önceki günler limite dahil edilmemeli (§3, G-6) — H-06")
    void withdraw_dunkuCekimler_limiteDahilEdilmemeli() {
        // §3: yalnızca o gün yapılmış SUCCESS çekimler toplanır. getDailyWithdrawalTotal() tarih filtresi
        // uygulamıyor. Zamanı kontrol etmek için dünkü bir çekim kaydını doğrudan repoya yazıyoruz. Rapor: H-06
        String no = standart(10_000);
        Transaction dunku = new Transaction(no, TransactionType.WITHDRAWAL, 4_500.0, 10_000.0,
                "Dünkü çekim (test verisi)", TransactionStatus.SUCCESS);
        dunku.setTimestamp(LocalDateTime.now().minusDays(1));
        transactionRepository.save(dunku);

        assertDoesNotThrow(() -> accountService.withdraw(no, 1_000.0),
                "Bugün hiç çekim yapılmadı, 1.000 TL günlük limitin altında");
    }

    // ===================== transfer =====================

    @Test
    @DisplayName("WB-27 transfer[amount==null] -> true dalı")
    void transfer_nullTutar() {
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer("1", "2", null));
    }

    @Test
    @DisplayName("WB-28 transfer[amount<=0] -> true dalı")
    void transfer_negatifTutar() {
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer("1", "2", -5.0));
    }

    @Test
    @DisplayName("WB-29 transfer[getAccount(from) bulunamadı] -> istisna dalı")
    void transfer_kaynakYok() {
        String hedef = standart(0);
        assertThrows(AccountNotFoundException.class, () -> accountService.transfer("1000000002", hedef, 5.0));
    }

    @Test
    @DisplayName("WB-30 validateTransferParties[source!=ACTIVE] -> true dalı")
    void transfer_kaynakAktifDegil() {
        String kaynak = standart(100);
        String hedef = standart(0);
        accountService.freezeAccount(kaynak);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 5.0));
    }

    @Test
    @DisplayName("WB-31 transfer[source.balance<amount] -> true dalı")
    void transfer_bakiyeYetersiz() {
        String kaynak = standart(10);
        String hedef = standart(0);
        assertThrows(InsufficientBalanceException.class, () -> accountService.transfer(kaynak, hedef, 11.0));
    }

    @Test
    @DisplayName("WB-32 transfer[tüm koşullar false] -> başarılı dal, iki TRANSFER kaydı")
    void transfer_basarili() {
        String kaynak = standart(100);
        String hedef = premium(5);
        accountService.transfer(kaynak, hedef, 60.0);
        assertEquals(40.0, bakiye(kaynak), TOLERANS);
        assertEquals(65.0, bakiye(hedef), TOLERANS);
        assertEquals(40.0, accountService.getTransactionHistory(kaynak).get(0).getBalanceAfter(), TOLERANS);
        assertEquals(65.0, accountService.getTransactionHistory(hedef).get(0).getBalanceAfter(), TOLERANS);
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-33 validateTransferParties hedefi kontrol etmiyor: FROZEN hedefe transfer reddedilmeli (R-4.3) — H-07")
    void transfer_hedefDurumuKontrolEdilmiyor() {
        // validateTransferParties() yalnızca source.getStatus() kontrol ediyor. Rapor: H-07
        String kaynak = standart(100);
        String hedef = standart(0);
        accountService.freezeAccount(hedef);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 10.0));
        assertEquals(100.0, bakiye(kaynak), TOLERANS);
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-34 transfer'de from==to kontrolü yok (R-4.4) — H-08")
    void transfer_ayniHesapKontroluYok() {
        // transfer() fromAccount.equals(toAccount) kontrolü içermiyor. Rapor: H-08
        String no = standart(100);
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(no, no, 10.0));
    }

    // ===================== freeze / unfreeze / close =====================

    @Test
    @DisplayName("WB-35 freezeAccount[status==CLOSED] -> true dalı")
    void freeze_kapali() {
        String no = standart(0);
        accountService.closeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(no));
    }

    @Test
    @DisplayName("WB-36 freezeAccount[status!=CLOSED] -> false dalı")
    void freeze_aktif() {
        String no = standart(0);
        assertEquals(AccountStatus.FROZEN, accountService.freezeAccount(no).getStatus());
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-37 freezeAccount yalnızca CLOSED'ı kontrol ediyor: FROZEN tekrar dondurulmamalı (R-5.1) — H-09")
    void freeze_zatenDondurulmus() {
        // R-5.1: yalnızca ACTIVE hesap dondurulabilir. Rapor: H-09
        String no = standart(0);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(no));
    }

    @Test
    @DisplayName("WB-38 unfreezeAccount[status!=FROZEN] -> true dalı")
    void unfreeze_aktif() {
        String no = standart(0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(no));
    }

    @Test
    @DisplayName("WB-39 unfreezeAccount[status==FROZEN] -> false dalı")
    void unfreeze_dondurulmus() {
        String no = standart(0);
        accountService.freezeAccount(no);
        assertEquals(AccountStatus.ACTIVE, accountService.unfreezeAccount(no).getStatus());
    }

    @Test
    @DisplayName("WB-40 closeAccount[status==CLOSED] -> true dalı")
    void close_zatenKapali() {
        String no = standart(0);
        accountService.closeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
    }

    @Test
    @DisplayName("WB-41 closeAccount[status!=CLOSED, bakiye 0] -> false dalı")
    void close_aktifSifirBakiye() {
        String no = standart(0);
        assertEquals(AccountStatus.CLOSED, accountService.closeAccount(no).getStatus());
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-42 closeAccount bakiye kontrolü yapmıyor (R-7.2) — H-10")
    void close_bakiyeKontroluYok() {
        // R-7.2: bakiye tam olarak 0 olmalıdır. Kodda bakiye koşulu yok. Rapor: H-10
        String no = standart(1_000);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
        assertEquals(AccountStatus.ACTIVE, accountService.getAccount(no).getStatus());
    }

    // ===================== calculateInterest =====================

    @Test
    @DisplayName("WB-43 calculateInterest[requireActive: status!=ACTIVE] -> true dalı")
    void interest_aktifDegil() {
        String no = standart(0);
        accountService.closeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.calculateInterest(no));
    }

    @Test
    @DisplayName("WB-44 calculateInterest[STANDARD dalı] — tam sayıya bölünebilen bakiye, INTEREST kaydı")
    void calculateInterest_standartHesap_dogruFaiz() {
        String no = standart(24_000);
        accountService.calculateInterest(no);
        assertEquals(24_060.0, bakiye(no), TOLERANS);
        Transaction kayit = accountService.getTransactionHistory(no).get(0);
        assertEquals(TransactionType.INTEREST, kayit.getType());
        assertEquals(60.0, kayit.getAmount(), TOLERANS);
    }

    @Test
    @DisplayName("WB-45 calculateInterest[PREMIUM dalı] — tam sayıya bölünebilen bakiye")
    void calculateInterest_premiumHesap_dogruFaiz() {
        String no = premium(24_000);
        accountService.calculateInterest(no);
        assertEquals(24_100.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-46 Faiz longValue() ve tam sayı bölmesiyle kuruşu kaybediyor (R-8.3) — H-11")
    void calculateInterest_kurusKaybi() {
        // long * int / 100 / 12 tam sayı bölmesi: 2500.50 PREMIUM -> 10.42 yerine 10.00. Rapor: H-11
        String no = premium(2_500.50);
        accountService.calculateInterest(no);
        assertEquals(2_510.92, bakiye(no), TOLERANS);
    }

    // ===================== TransactionService.record — FAILED kayıtları =====================

    @Test
    @Tag("hata")
    @DisplayName("WB-47 Reddedilen yatırma için DEPOSIT/FAILED kaydı oluşmalı (R-2.7, §6) — H-12")
    void reddedilenYatirma_failedKaydiOlusmali() {
        // TransactionService.record() her zaman SUCCESS yazıyor, reddedilen denemeler hiç kaydedilmiyor. Rapor: H-12
        String no = standart(100);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(no, 20_000.0));
        List<Transaction> gecmis = accountService.getTransactionHistory(no);
        assertTrue(gecmis.stream().anyMatch(t -> t.getType() == TransactionType.DEPOSIT
                && t.getStatus() == TransactionStatus.FAILED
                && Math.abs(t.getBalanceAfter() - 100.0) < TOLERANS),
                "DEPOSIT/FAILED kaydı bulunamadı");
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-48 Reddedilen çekim için WITHDRAWAL/FAILED kaydı oluşmalı (R-3.8, §6) — H-12")
    void reddedilenCekim_failedKaydiOlusmali() {
        // R-3.8: reddedilen çekim denemesi WITHDRAWAL/FAILED olarak kaydedilir. Rapor: H-12
        String no = standart(100);
        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw(no, 500.0));
        assertTrue(accountService.getTransactionHistory(no).stream()
                .anyMatch(t -> t.getType() == TransactionType.WITHDRAWAL
                        && t.getStatus() == TransactionStatus.FAILED),
                "WITHDRAWAL/FAILED kaydı bulunamadı");
    }

    @Test
    @DisplayName("WB-49 Olmayan hesaba istek işlem kaydı oluşturmaz (§6)")
    void olmayanHesap_kayitOlusmaz() {
        assertThrows(AccountNotFoundException.class, () -> accountService.deposit("1000000003", 10.0));
        assertTrue(transactionRepository.findByAccountNumberOrderByTimestampDescIdDesc("1000000003").isEmpty());
    }
}
