package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Birden fazla feature dosyasında kullanılan ortak adımlar ve senaryo durumu.
 *
 * <p>cucumber-spring her senaryo için glue sınıflarının yeni bir örneğini oluşturur. Diğer adım sınıfları
 * bu sınıfı @Autowired ile alır ve aynı senaryo içinde aynı örneği paylaşır. Böylece "hesap" ve
 * "yakalanan hata" bilgisi adım sınıfları arasında taşınır, aynı adım cümlesi iki sınıfta tanımlanmaz.
 */
public class OrtakAdimlar {

    private static final double TOLERANS = 0.001;

    @Autowired
    private AccountService accountService;

    private String hesapNo;
    private final Map<String, String> adliHesaplar = new HashMap<>();
    private RuntimeException hata;
    private Double oncekiBakiye;

    // ===================== Senaryo durumuna erişim (diğer adım sınıfları için) =====================

    AccountService servis() {
        return accountService;
    }

    String hesapNo() {
        return hesapNo;
    }

    void hesapNo(String no) {
        this.hesapNo = no;
    }

    String adliHesap(String ad) {
        String no = adliHesaplar.get(ad);
        assertNotNull(no, "Senaryoda '" + ad + "' adlı hesap tanımlanmamış");
        return no;
    }

    /** Bir işlemi dener; reddedilirse hatayı saklar. Ana hesabın önceki bakiyesini de kaydeder. */
    void dene(Runnable islem) {
        oncekiBakiye = hesapNo == null ? null : accountService.getAccount(hesapNo).getBalance();
        hata = null;
        try {
            islem.run();
        } catch (RuntimeException e) {
            hata = e;
        }
    }

    static AccountStatus durumCevir(String durum) {
        switch (durum) {
            case "aktif":
                return AccountStatus.ACTIVE;
            case "dondurulmuş":
                return AccountStatus.FROZEN;
            case "kapalı":
                return AccountStatus.CLOSED;
            default:
                throw new IllegalArgumentException("Bilinmeyen durum: " + durum);
        }
    }

    void durumaGetir(String no, String durum) {
        switch (durum) {
            case "aktif":
                break;
            case "dondurulmuş":
                accountService.freezeAccount(no);
                break;
            case "kapalı":
                accountService.closeAccount(no);
                break;
            default:
                throw new IllegalArgumentException("Bilinmeyen durum: " + durum);
        }
    }

    // ===================== Given =====================

    @Given("bakiyesi {double} TL olan bir {word} hesap vardır")
    public void hesapVardir(double bakiye, String tur) {
        hesapNo = accountService.createAccount("BDD Müşteri", tur, bakiye).getAccountNumber();
    }

    @Given("hesabın durumu {string} olsun")
    public void hesabinDurumu(String durum) {
        durumaGetir(hesapNo, durum);
    }

    @Given("{string} adına bakiyesi {double} TL olan aktif bir hesap vardır")
    public void adliHesapVardir(String ad, double bakiye) {
        adliHesaplar.put(ad, accountService.createAccount(ad, "STANDARD", bakiye).getAccountNumber());
    }

    @Given("{string} hesabının durumu {string} olsun")
    public void adliHesabinDurumu(String ad, String durum) {
        durumaGetir(adliHesap(ad), durum);
    }

    // ===================== Then =====================

    @Then("işlem başarılı olmalıdır")
    public void islemBasariliOlmalidir() {
        assertNull(hata, () -> "İşlemin başarılı olması bekleniyordu ama reddedildi: " + hata.getMessage());
    }

    @Then("işlem {string} gerekçesiyle reddedilmelidir")
    public void islemReddedilmelidir(String gerekce) {
        assertNotNull(hata, "İşlemin '" + gerekce + "' gerekçesiyle reddedilmesi bekleniyordu ama başarılı oldu");
        assertInstanceOf(gerekceSinifi(gerekce), hata,
                () -> "Beklenen gerekçe '" + gerekce + "', gerçekleşen: " + hata.getClass().getSimpleName()
                        + " (" + hata.getMessage() + ")");
    }

    @Then("işlemin sonucu {string} olmalıdır")
    public void islemSonucu(String sonuc) {
        if ("kabul".equals(sonuc)) {
            islemBasariliOlmalidir();
        } else {
            islemReddedilmelidir(sonuc);
        }
    }

    @Then("hesap bakiyesi {double} TL olmalıdır")
    public void hesapBakiyesi(double beklenen) {
        assertEquals(beklenen, accountService.getAccount(hesapNo).getBalance(), TOLERANS);
    }

    @Then("hesap bakiyesi değişmemelidir")
    public void hesapBakiyesiDegismemelidir() {
        assertNotNull(oncekiBakiye, "Önceki bakiye kaydedilmemiş");
        assertEquals(oncekiBakiye, accountService.getAccount(hesapNo).getBalance(), TOLERANS);
    }

    @Then("{string} hesabının bakiyesi {double} TL olmalıdır")
    public void adliHesapBakiyesi(String ad, double beklenen) {
        assertEquals(beklenen, accountService.getAccount(adliHesap(ad)).getBalance(), TOLERANS);
    }

    @Then("hesabın durumu {string} olmalıdır")
    public void hesabinDurumuOlmalidir(String durum) {
        assertEquals(durumCevir(durum), accountService.getAccount(hesapNo).getStatus());
    }

    @Then("işlem geçmişinde {word} türünde {word} durumunda bir kayıt bulunmalıdır")
    public void gecmisteKayitBulunmalidir(String tur, String durum) {
        TransactionType tip = TransactionType.valueOf(tur);
        TransactionStatus status = TransactionStatus.valueOf(durum);
        List<Transaction> gecmis = accountService.getTransactionHistory(hesapNo);
        assertTrue(gecmis.stream().anyMatch(t -> t.getType() == tip && t.getStatus() == status),
                "İşlem geçmişinde " + tur + "/" + durum + " kaydı yok. Geçmiş: " + gecmis.size() + " kayıt");
    }

    private static Class<? extends RuntimeException> gerekceSinifi(String gerekce) {
        switch (gerekce) {
            case "geçersiz girdi":
            case "geçersiz tutar":
                return IllegalArgumentException.class;
            case "hesap durumu":
                return InvalidAccountStateException.class;
            case "yetersiz bakiye":
                return InsufficientBalanceException.class;
            case "limit aşımı":
                return LimitExceededException.class;
            case "hesap bulunamadı":
                return AccountNotFoundException.class;
            default:
                fail("Bilinmeyen gerekçe: " + gerekce);
                return null;
        }
    }
}
