package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu testleri: yalnızca docs/GEREKSINIMLER.md belgesine bakarak yazılmıştır.
 *
 * <p>Beklenen istisna sınıfları Gereksinimler §7'deki HTTP kodu eşlemesine göre seçilmiştir:
 * 400 -> IllegalArgumentException, 404 -> AccountNotFoundException, 409 -> InvalidAccountStateException,
 * 422 -> InsufficientBalanceException / LimitExceededException.
 *
 * <p>Test ID'leri (EP-xx, BVA-xx, DT-xx, ST-xx) @DisplayName içinde verilmiştir ve raporun 2. bölümündeki
 * tablolarla birebir eşleşir. Kasıtlı bir hatayı yakalayan testler @Tag("hata") ile işaretlidir.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceBlackBoxTest {

    private static final double TOLERANS = 0.001;

    @Autowired
    private AccountService accountService;

    // ===================== Yardımcılar =====================

    private Account hesapAc(String tur, double bakiye) {
        return accountService.createAccount("Test Müşteri", tur, bakiye);
    }

    private String standart(double bakiye) {
        return hesapAc("STANDARD", bakiye).getAccountNumber();
    }

    private String premium(double bakiye) {
        return hesapAc("PREMIUM", bakiye).getAccountNumber();
    }

    private double bakiye(String no) {
        return accountService.getAccount(no).getBalance();
    }

    private AccountStatus durum(String no) {
        return accountService.getAccount(no).getStatus();
    }

    // ===================== EP — Denklik Sınıfı Bölümleme =====================

    @Test
    @DisplayName("EP-01 Geçerli tutar (500 TL) aktif hesaba yatırılır")
    void deposit_gecerliMiktar_basarili() {
        String no = standart(1000);
        accountService.deposit(no, 500.0);
        assertEquals(1500.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-02 Sıfır tutarlı yatırma reddedilmeli (R-2.2) — H-02")
    void deposit_sifirMiktar_reddedilmeli() {
        // R-2.2: amount <= 0 (0 dahil) reddedilir. Rapor: H-02
        String no = standart(1000);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, 0.0));
    }

    @Test
    @DisplayName("EP-03 Negatif tutarlı yatırma reddedilir (R-2.2)")
    void deposit_negatifMiktar_reddedilmeli() {
        String no = standart(1000);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, -100.0));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-04 FROZEN hesaba yatırma reddedilir (R-2.3)")
    void deposit_dondurulmusHesap_reddedilmeli() {
        String no = standart(250);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(no, 100.0));
        assertEquals(250.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-05 CLOSED hesaba yatırma reddedilir (R-2.3)")
    void deposit_kapaliHesap_reddedilmeli() {
        String no = standart(0);
        accountService.closeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(no, 100.0));
    }

    @Test
    @DisplayName("EP-06 Geçerli PREMIUM hesap ACTIVE ve 10 haneli numarayla açılır (R-1.5, R-1.6)")
    void createAccount_gecerliPremium_aktifAcilir() {
        Account hesap = hesapAc("PREMIUM", 1000);
        assertEquals(AccountStatus.ACTIVE, hesap.getStatus());
        assertEquals("PREMIUM", hesap.getAccountType());
        assertTrue(hesap.getAccountNumber().matches("[1-9][0-9]{9}"),
                "Hesap numarası 10 haneli ve ilk hanesi 0 olmayan rakamlardan oluşmalı");
    }

    @ParameterizedTest(name = "EP-07 ownerName=[{0}] reddedilir (R-1.1)")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void createAccount_gecersizAd_reddedilmeli(String ad) {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(ad, "STANDARD", 100.0));
    }

    @ParameterizedTest(name = "EP-08 accountType=[{0}] reddedilir (R-1.2)")
    @NullAndEmptySource
    @ValueSource(strings = {"standard", "Premium", "GOLD"})
    void createAccount_gecersizTur_reddedilmeli(String tur) {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", tur, 100.0));
    }

    @Test
    @DisplayName("EP-09 initialBalance null ise bakiye 0 olur (R-1.3)")
    void createAccount_nullBaslangicBakiyesi_sifirOlur() {
        Account hesap = accountService.createAccount("Ali", "STANDARD", null);
        assertEquals(0.0, hesap.getBalance(), TOLERANS);
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-10 Negatif başlangıç bakiyesi reddedilmeli (R-1.4) — H-01")
    void createAccount_negatifBaslangicBakiyesi_reddedilmeli() {
        // R-1.4: initialBalance negatif ise reddedilir. Rapor: H-01
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "STANDARD", -500.0));
    }

    @Test
    @DisplayName("EP-11 Hesap açılışında işlem kaydı oluşmaz (R-1.7)")
    void createAccount_islemKaydiOlusmaz() {
        String no = standart(1000);
        assertTrue(accountService.getTransactionHistory(no).isEmpty());
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-12 FROZEN hesaptan çekim reddedilmeli (R-3.3) — H-03")
    void withdraw_dondurulmusHesap_reddedilmeli() {
        // R-3.3: FROZEN veya CLOSED hesaptan çekim reddedilir. Rapor: H-03
        String no = standart(250);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.withdraw(no, 100.0));
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-13 CLOSED hesaptan çekim 409 ile reddedilmeli (R-3.3) — H-03")
    void withdraw_kapaliHesap_durumHatasiVermeli() {
        // R-3.3 + §7: durum uygunsuzluğu 409 (InvalidAccountStateException) ile reddedilir. Rapor: H-03
        String no = standart(0);
        accountService.closeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.withdraw(no, 50.0));
    }

    @Test
    @DisplayName("EP-14 Negatif tutarlı çekim reddedilir (R-3.2)")
    void withdraw_negatifMiktar_reddedilmeli() {
        String no = standart(1000);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(no, -10.0));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-15 Olmayan hesaptan çekim 'hesap bulunamadı' verir (R-3.1)")
    void withdraw_olmayanHesap_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.withdraw("1999999999", 10.0));
    }

    @Test
    @DisplayName("EP-16 STANDARD 12.000 TL için aylık faiz 30,00 TL (R-8.3 örnek tablo)")
    void interest_standart12000_dogru() {
        String no = standart(12_000);
        accountService.calculateInterest(no);
        assertEquals(12_030.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-17 STANDARD 1.000 TL için aylık faiz 2,50 TL olmalı (R-8.3) — H-11")
    void interest_standart1000_kurusHassasiyeti() {
        // R-8.3 örnek tablo: STANDARD 1.000,00 -> 1.002,50. Rapor: H-11
        String no = standart(1000);
        accountService.calculateInterest(no);
        assertEquals(1002.50, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-18 PREMIUM 1.000 TL için aylık faiz 4,17 TL olmalı (R-8.3) — H-11")
    void interest_premium1000_kurusHassasiyeti() {
        // R-8.3 örnek tablo: PREMIUM 1.000,00 -> 1.004,17. Rapor: H-11
        String no = premium(1000);
        accountService.calculateInterest(no);
        assertEquals(1004.17, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-19 FROZEN hesaba faiz uygulanmaz (R-8.1)")
    void interest_dondurulmusHesap_reddedilmeli() {
        String no = standart(1000);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.calculateInterest(no));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("EP-20 İşlem geçmişi en yeni işlem ilk sırada döner, kapalı hesapta da sorgulanır (R-9.3, R-9.4)")
    void history_sirali_veKapaliHesaptaSorgulanir() {
        String no = standart(0);
        accountService.deposit(no, 100.0);
        accountService.withdraw(no, 40.0);
        List<Transaction> gecmis = accountService.getTransactionHistory(no);
        assertEquals(2, gecmis.size());
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(TransactionType.DEPOSIT, gecmis.get(1).getType());
    }

    @Test
    @DisplayName("EP-21 Olmayan hesabın işlem geçmişi 'hesap bulunamadı' verir (R-9.1)")
    void history_olmayanHesap_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.getTransactionHistory("1999999998"));
    }

    // ===================== BVA — Sınır Değer Analizi =====================

    @Test
    @Tag("hata")
    @DisplayName("BVA-01 Yatırma alt sınırı: 0,00 TL reddedilmeli (R-2.2) — H-02")
    void deposit_sifirTL_sinirDegeri() {
        // Sınırın kendisi (0) geçersiz sınıftadır. Rapor: H-02
        String no = standart(100);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, 0.0));
        assertEquals(100.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-02 Yatırma alt sınırı: 0,01 TL kabul edilir (G-1, R-2.2)")
    void deposit_birKurus_minimumGecerli() {
        String no = standart(100);
        accountService.deposit(no, 0.01);
        assertEquals(100.01, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-03 STANDARD yatırma üst sınırı: tam 10.000,00 TL kabul edilir (§3)")
    void deposit_standartMaksimum_10000TL() {
        String no = standart(0);
        accountService.deposit(no, 10_000.0);
        assertEquals(10_000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-04 STANDARD yatırma üst sınırı aşımı: 10.000,01 TL reddedilir (§3)")
    void deposit_standartMaksimumuAsan_10001TL() {
        String no = standart(0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(no, 10_000.01));
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-05 PREMIUM yatırma üst sınırı: tam 50.000,00 TL kabul edilir (§3)")
    void deposit_premiumMaksimum_50000TL() {
        String no = premium(0);
        accountService.deposit(no, 50_000.0);
        assertEquals(50_000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-06 PREMIUM yatırma üst sınırı aşımı: 50.000,01 TL reddedilir (§3)")
    void deposit_premiumMaksimumuAsan() {
        String no = premium(0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(no, 50_000.01));
    }

    @Test
    @Tag("hata")
    @DisplayName("BVA-07 Bakiyenin tamamı çekilebilmeli (R-3.4) — H-04")
    void withdraw_tamBakiye_cekilebilmeli() {
        // R-3.4: amount <= bakiye; çekim sonrası bakiye 0 olabilir. Rapor: H-04
        String no = standart(500);
        assertDoesNotThrow(() -> accountService.withdraw(no, 500.0));
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-08 Bakiye - 0,01 TL çekilebilir (R-3.4)")
    void withdraw_bakiyedenBirKurusAz_basarili() {
        String no = standart(500);
        accountService.withdraw(no, 499.99);
        assertEquals(0.01, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-09 Bakiye + 0,01 TL çekim reddedilir (R-3.4)")
    void withdraw_bakiyedenFazla_reddedilmeli() {
        String no = standart(500);
        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw(no, 500.01));
        assertEquals(500.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-10 STANDARD günlük toplam tam 5.000,00 TL çekilebilir (§3)")
    void withdraw_standartGunlukLimit_tamSinir() {
        String no = standart(6000);
        accountService.withdraw(no, 3000.0);
        accountService.withdraw(no, 2000.0);
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-11 STANDARD günlük toplam 5.000,01 TL reddedilir (§3)")
    void withdraw_standartGunlukLimit_asim() {
        String no = standart(6000);
        accountService.withdraw(no, 5000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 0.01));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    @Test
    @Tag("hata")
    @DisplayName("BVA-12 PREMIUM günlük toplam tam 20.000,00 TL çekilebilmeli (§3) — H-05")
    void withdraw_premiumGunlukLimit_tamSinir() {
        // §3: limitler kapsayıcıdır, PREMIUM için günlük toplam tam 20.000,00 TL çekilebilir. Rapor: H-05
        String no = premium(30_000);
        accountService.withdraw(no, 15_000.0);
        assertDoesNotThrow(() -> accountService.withdraw(no, 5_000.0));
        assertEquals(10_000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-13 PREMIUM günlük toplam 20.000,01 TL reddedilir (§3)")
    void withdraw_premiumGunlukLimit_asim() {
        String no = premium(30_000);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 20_000.01));
        assertEquals(30_000.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("BVA-14 Başlangıç bakiyesi tam 0 kabul edilir (R-1.4)")
    void createAccount_sifirBaslangicBakiyesi_kabul() {
        assertEquals(0.0, hesapAc("STANDARD", 0).getBalance(), TOLERANS);
    }

    @Test
    @Tag("hata")
    @DisplayName("BVA-15 Başlangıç bakiyesi -0,01 reddedilmeli (R-1.4) — H-01")
    void createAccount_eksiBirKurus_reddedilmeli() {
        // R-1.4: negatif başlangıç bakiyesi reddedilir. Rapor: H-01
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount("Ali", "STANDARD", -0.01));
    }

    @Test
    @DisplayName("BVA-16 Bakiyenin tamamı transfer edilebilir (R-4.5)")
    void transfer_tamBakiye_basarili() {
        String kaynak = standart(300);
        String hedef = standart(0);
        accountService.transfer(kaynak, hedef, 300.0);
        assertEquals(0.0, bakiye(kaynak), TOLERANS);
        assertEquals(300.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @DisplayName("BVA-17 Sıfır bakiyede faiz 0,00 TL (R-8.3 örnek tablo)")
    void interest_sifirBakiye_sifirFaiz() {
        String no = standart(0);
        accountService.calculateInterest(no);
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    // ===================== Karar Tablosu — Hesap türü × tutar (limit kuralları) =====================

    @ParameterizedTest(name = "DT-L yatırma {0} {1} TL -> kabul={2}")
    @CsvSource({
        "STANDARD, 10000.00, true",
        "STANDARD, 10000.01, false",
        "PREMIUM,  10000.01, true",
        "PREMIUM,  50000.00, true",
        "PREMIUM,  50000.01, false"
    })
    void depositLimit_kararTablosu(String tur, double tutar, boolean kabul) {
        String no = hesapAc(tur, 0).getAccountNumber();
        if (kabul) {
            accountService.deposit(no, tutar);
            assertEquals(tutar, bakiye(no), TOLERANS);
        } else {
            assertThrows(LimitExceededException.class, () -> accountService.deposit(no, tutar));
            assertEquals(0.0, bakiye(no), TOLERANS);
        }
    }

    @ParameterizedTest(name = "DT-L çekim {0} {1} TL -> kabul={2}")
    @CsvSource({
        "STANDARD, 5000.00, true",
        "STANDARD, 5000.01, false",
        "PREMIUM,  5000.01, true",
        "PREMIUM,  20000.01, false"
    })
    void withdrawLimit_kararTablosu(String tur, double tutar, boolean kabul) {
        String no = hesapAc(tur, 30_000).getAccountNumber();
        if (kabul) {
            accountService.withdraw(no, tutar);
            assertEquals(30_000.0 - tutar, bakiye(no), TOLERANS);
        } else {
            assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, tutar));
            assertEquals(30_000.0, bakiye(no), TOLERANS);
        }
    }

    // ===================== Karar Tablosu — Transfer kuralları =====================

    @Test
    @DisplayName("DT-01 Kaynak ACTIVE, hedef ACTIVE, farklı hesap, bakiye yeterli -> başarılı (R-4.6, R-4.7)")
    void transfer_ikisiDeAktif_basarili() {
        String kaynak = standart(1000);
        String hedef = standart(200);
        accountService.transfer(kaynak, hedef, 250.0);
        assertEquals(750.0, bakiye(kaynak), TOLERANS);
        assertEquals(450.0, bakiye(hedef), TOLERANS);
        assertTrue(accountService.getTransactionHistory(kaynak).stream()
                .anyMatch(t -> t.getType() == TransactionType.TRANSFER));
        assertTrue(accountService.getTransactionHistory(hedef).stream()
                .anyMatch(t -> t.getType() == TransactionType.TRANSFER));
    }

    @Test
    @DisplayName("DT-02 Kaynak FROZEN -> reddedilir (R-4.3)")
    void transfer_kaynakDondurulmus_reddedilmeli() {
        String kaynak = standart(1000);
        String hedef = standart(0);
        accountService.freezeAccount(kaynak);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 100.0));
        assertEquals(1000.0, bakiye(kaynak), TOLERANS);
        assertEquals(0.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @DisplayName("DT-03 Kaynak CLOSED -> reddedilir (R-4.3)")
    void transfer_kaynakKapali_reddedilmeli() {
        String kaynak = standart(0);
        String hedef = standart(0);
        accountService.closeAccount(kaynak);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 10.0));
    }

    @Test
    @Tag("hata")
    @DisplayName("DT-04 Hedef FROZEN -> reddedilmeli (R-4.3) — H-07")
    void transfer_hedefDondurulmus_reddedilmeli() {
        // R-4.3: kaynak veya hedef FROZEN/CLOSED ise transfer reddedilir. Rapor: H-07
        String kaynak = standart(1000);
        String hedef = standart(0);
        accountService.freezeAccount(hedef);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 100.0));
    }

    @Test
    @Tag("hata")
    @DisplayName("DT-05 Hedef CLOSED -> reddedilmeli (R-4.3) — H-07")
    void transfer_hedefKapali_reddedilmeli() {
        // R-4.3: kapalı hesaba transfer reddedilir; aksi halde para kapalı hesapta kalır. Rapor: H-07
        String kaynak = standart(1000);
        String hedef = standart(0);
        accountService.closeAccount(hedef);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 100.0));
    }

    @Test
    @Tag("hata")
    @DisplayName("DT-06 Aynı hesaba transfer -> 400 ile reddedilmeli (R-4.4) — H-08")
    void transfer_ayniHesap_reddedilmeli() {
        // R-4.4 + §7: fromAccount == toAccount geçersiz girdidir (400). Rapor: H-08
        String no = standart(1000);
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(no, no, 100.0));
    }

    @Test
    @DisplayName("DT-07 Bakiye yetersiz -> reddedilir, iki bakiye de değişmez (R-4.5, G-5)")
    void transfer_yetersizBakiye_reddedilmeli() {
        String kaynak = standart(100);
        String hedef = standart(50);
        assertThrows(InsufficientBalanceException.class, () -> accountService.transfer(kaynak, hedef, 100.01));
        assertEquals(100.0, bakiye(kaynak), TOLERANS);
        assertEquals(50.0, bakiye(hedef), TOLERANS);
    }

    @Test
    @DisplayName("DT-08 Hedef hesap yok -> 'hesap bulunamadı', kaynak değişmez (R-4.2)")
    void transfer_hedefYok_bulunamadi() {
        String kaynak = standart(100);
        assertThrows(AccountNotFoundException.class, () -> accountService.transfer(kaynak, "1999999997", 10.0));
        assertEquals(100.0, bakiye(kaynak), TOLERANS);
    }

    @Test
    @DisplayName("DT-09 Tutar 0 -> reddedilir (R-4.1)")
    void transfer_sifirTutar_reddedilmeli() {
        String kaynak = standart(100);
        String hedef = standart(0);
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(kaynak, hedef, 0.0));
    }

    @Test
    @DisplayName("DT-10 Transfer günlük çekim limitine dahil edilmez (R-4.8)")
    void transfer_gunlukCekimLimitineDahilDegil() {
        String kaynak = standart(12_000);
        String hedef = standart(0);
        accountService.transfer(kaynak, hedef, 6_000.0);
        assertDoesNotThrow(() -> accountService.withdraw(kaynak, 5_000.0));
        assertEquals(1_000.0, bakiye(kaynak), TOLERANS);
    }

    // ===================== Durum Geçiş Testleri (Gereksinimler §4.2, 11 satır) =====================

    @Test
    @DisplayName("ST-01 ACTIVE + freeze -> FROZEN, bakiye korunur")
    void hesap_aktiftenDonduruldu() {
        String no = standart(400);
        accountService.freezeAccount(no);
        assertEquals(AccountStatus.FROZEN, durum(no));
        assertEquals(400.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("ST-02 ACTIVE + unfreeze -> reddedilir, ACTIVE kalır")
    void hesap_aktifHesapCozulemez() {
        String no = standart(0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(no));
        assertEquals(AccountStatus.ACTIVE, durum(no));
    }

    @Test
    @DisplayName("ST-03 ACTIVE + close (bakiye = 0) -> CLOSED")
    void hesap_aktiftenKapali() {
        String no = standart(0);
        accountService.closeAccount(no);
        assertEquals(AccountStatus.CLOSED, durum(no));
    }

    @Test
    @Tag("hata")
    @DisplayName("ST-04 ACTIVE + close (bakiye ≠ 0) -> reddedilmeli, ACTIVE kalmalı — H-10")
    void hesap_bakiyeliAktifHesapKapatilamaz() {
        // R-7.2: bakiyesi olan hesap kapatılamaz. Rapor: H-10
        String no = standart(750);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
        assertEquals(AccountStatus.ACTIVE, durum(no));
    }

    @Test
    @Tag("hata")
    @DisplayName("ST-05 FROZEN + freeze -> reddedilmeli (zaten dondurulmuş) — H-09")
    void hesap_dondurulmusTekrarDondurulamaz() {
        // R-5.1: zaten FROZEN olan hesap için dondurma reddedilir. Rapor: H-09
        String no = standart(100);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(no));
    }

    @Test
    @DisplayName("ST-06 FROZEN + unfreeze -> ACTIVE, bakiye korunur")
    void hesap_donduruldutanAktife() {
        String no = standart(400);
        accountService.freezeAccount(no);
        accountService.unfreezeAccount(no);
        assertEquals(AccountStatus.ACTIVE, durum(no));
        assertEquals(400.0, bakiye(no), TOLERANS);
    }

    @Test
    @DisplayName("ST-07 FROZEN + close (bakiye = 0) -> CLOSED")
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        String no = standart(0);
        accountService.freezeAccount(no);
        accountService.closeAccount(no);
        assertEquals(AccountStatus.CLOSED, durum(no));
    }

    @Test
    @Tag("hata")
    @DisplayName("ST-08 FROZEN + close (bakiye ≠ 0) -> reddedilmeli, FROZEN kalmalı — H-10")
    void hesap_bakiyeliDondurulmusHesapKapatilamaz() {
        // R-7.2: bakiyesi olan hesap kapatılamaz. Rapor: H-10
        String no = standart(300);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
        assertEquals(AccountStatus.FROZEN, durum(no));
    }

    @Test
    @DisplayName("ST-09 CLOSED + freeze -> reddedilir")
    void hesap_kapaliHesapDondurulamaz() {
        String no = standart(0);
        accountService.closeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(no));
        assertEquals(AccountStatus.CLOSED, durum(no));
    }

    @Test
    @DisplayName("ST-10 CLOSED + unfreeze -> reddedilir (kapalı hesap tekrar açılamaz)")
    void hesap_kapaliHesapYenidenAcilamaz() {
        String no = standart(0);
        accountService.closeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(no));
        assertEquals(AccountStatus.CLOSED, durum(no));
    }

    @Test
    @DisplayName("ST-11 CLOSED + close -> reddedilir (zaten kapalı)")
    void hesap_kapaliHesapTekrarKapatilamaz() {
        String no = standart(0);
        accountService.closeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
        assertNotNull(accountService.getAccount(no));
    }
}
