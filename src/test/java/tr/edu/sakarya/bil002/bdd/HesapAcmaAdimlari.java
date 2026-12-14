package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * hesap_acma.feature adımları.
 *
 * <p>Feature dosyasında boş bırakılan başlangıç bakiyesi "gönderilmedi" (null) anlamına gelir.
 */
public class HesapAcmaAdimlari {

    @Autowired
    private OrtakAdimlar ortak;

    @When("{string} adına {string} türünde {string} TL başlangıç bakiyesiyle hesap açılır")
    public void hesapAcilir(String ad, String tur, String bakiye) {
        Double baslangic = bakiye.isEmpty() ? null : Double.valueOf(bakiye);
        ortak.dene(() -> ortak.hesapNo(ortak.servis().createAccount(ad, tur, baslangic).getAccountNumber()));
    }

    @When("{string} adına {string} türünde başlangıç bakiyesi belirtilmeden hesap açılır")
    public void bakiyesizHesapAcilir(String ad, String tur) {
        ortak.dene(() -> ortak.hesapNo(ortak.servis().createAccount(ad, tur, null).getAccountNumber()));
    }

    @Then("hesap numarası ilk hanesi 0 olmayan 10 haneli bir sayı olmalıdır")
    public void hesapNumarasi() {
        assertTrue(ortak.hesapNo().matches("[1-9][0-9]{9}"), "Geçersiz hesap numarası: " + ortak.hesapNo());
    }

    @Then("hesabın işlem geçmişi boş olmalıdır")
    public void islemGecmisiBos() {
        assertTrue(ortak.servis().getTransactionHistory(ortak.hesapNo()).isEmpty());
    }
}
