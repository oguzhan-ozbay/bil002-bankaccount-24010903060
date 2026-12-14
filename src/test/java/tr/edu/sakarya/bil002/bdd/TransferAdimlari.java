package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * transfer.feature adımları.
 */
public class TransferAdimlari {

    @Autowired
    private OrtakAdimlar ortak;

    @When("{string} hesabından {string} hesabına {double} TL transfer edilir")
    public void transferEdilir(String kaynak, String hedef, double tutar) {
        String kaynakNo = ortak.adliHesap(kaynak);
        String hedefNo = ortak.adliHesap(hedef);
        ortak.dene(() -> ortak.servis().transfer(kaynakNo, hedefNo, tutar));
    }

    @When("{string} hesabından var olmayan bir hesaba {double} TL transfer edilir")
    public void olmayanHesabaTransfer(String kaynak, double tutar) {
        String kaynakNo = ortak.adliHesap(kaynak);
        ortak.dene(() -> ortak.servis().transfer(kaynakNo, "1000000000", tutar));
    }
}
