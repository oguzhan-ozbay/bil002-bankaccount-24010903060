package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * hesap_durumu.feature adımları.
 */
public class HesapDurumuAdimlari {

    @Autowired
    private OrtakAdimlar ortak;

    @When("hesap üzerinde {string} işlemi yapılır")
    public void durumIslemiYapilir(String islem) {
        String no = ortak.hesapNo();
        switch (islem) {
            case "dondurma":
                ortak.dene(() -> ortak.servis().freezeAccount(no));
                break;
            case "çözme":
                ortak.dene(() -> ortak.servis().unfreezeAccount(no));
                break;
            case "kapatma":
                ortak.dene(() -> ortak.servis().closeAccount(no));
                break;
            default:
                throw new IllegalArgumentException("Bilinmeyen işlem: " + islem);
        }
    }
}
