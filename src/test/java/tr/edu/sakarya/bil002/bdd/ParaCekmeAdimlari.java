package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * para_cekme.feature adımları.
 */
public class ParaCekmeAdimlari {

    @Autowired
    private OrtakAdimlar ortak;

    @Given("bugün hesaptan daha önce {double} TL çekilmiştir")
    public void dahaOnceCekilmistir(double tutar) {
        ortak.servis().withdraw(ortak.hesapNo(), tutar);
    }

    @When("hesaptan {double} TL çekilir")
    public void hesaptanCekilir(double tutar) {
        ortak.dene(() -> ortak.servis().withdraw(ortak.hesapNo(), tutar));
    }
}
