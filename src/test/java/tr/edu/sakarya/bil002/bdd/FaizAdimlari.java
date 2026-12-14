package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionType;

/**
 * faiz.feature adımları.
 */
public class FaizAdimlari {

    @Autowired
    private OrtakAdimlar ortak;

    @When("aylık faiz uygulanır")
    public void aylikFaizUygulanir() {
        ortak.dene(() -> ortak.servis().calculateInterest(ortak.hesapNo()));
    }

    @Then("işlem geçmişindeki faiz kaydının tutarı {double} TL olmalıdır")
    public void faizKaydiTutari(double beklenen) {
        Transaction faiz = ortak.servis().getTransactionHistory(ortak.hesapNo()).stream()
                .filter(t -> t.getType() == TransactionType.INTEREST)
                .findFirst()
                .orElseThrow(() -> new AssertionError("INTEREST kaydı bulunamadı"));
        assertEquals(beklenen, faiz.getAmount(), 0.001);
    }
}
