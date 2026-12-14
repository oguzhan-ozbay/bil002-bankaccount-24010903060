package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Eşzamanlılık testi (beyaz kutu): deposit() bakiyeyi "oku -> topla -> yaz" biçiminde günceller ve hesap
 * satırında kilit ya da sürüm (@Version) kullanmaz. Aynı hesaba paralel yatırmalarda güncelleme kaybı
 * (lost update) beklenir. Aynı bulgu canlı serviste JMeter ile de gösterilir (Rapor Bölüm 7).
 *
 * <p>Ölçüt zamanlamadan bağımsızdır: her başarılı yatırma bir DEPOSIT/SUCCESS kaydı üretir (INSERT kaybolmaz).
 * Bu yüzden son bakiye = başlangıç + (başarılı yatırma sayısı × tutar) olmalıdır (R-2.5).
 */
@SpringBootTest
class EsZamanliIslemTest {

    private static final int IS_PARCACIGI = 16;
    private static final int ISTEK_SAYISI = 400;
    private static final double TUTAR = 10.0;

    @Autowired
    private AccountService accountService;

    @Test
    @Tag("hata")
    @DisplayName("CC-01 Aynı hesaba eşzamanlı yatırmalarda bakiye tutarlı kalmalı (R-2.5, G-4) — H-15")
    void esZamanliYatirma_bakiyeTutarliKalmali() throws Exception {
        // R-2.5: her başarılı işlemde yeni bakiye = eski bakiye + amount. Rapor: H-15
        String no = accountService.createAccount("Eşzamanlı", "STANDARD", 1_000.0).getAccountNumber();
        ExecutorService havuz = Executors.newFixedThreadPool(IS_PARCACIGI);
        CountDownLatch baslat = new CountDownLatch(1);
        AtomicInteger basarili = new AtomicInteger();
        List<Future<?>> isler = new ArrayList<>();
        for (int i = 0; i < ISTEK_SAYISI; i++) {
            isler.add(havuz.submit(() -> {
                baslat.await();
                try {
                    accountService.deposit(no, TUTAR);
                    basarili.incrementAndGet();
                } catch (RuntimeException e) {
                    // Kilit zaman aşımı vb. reddedilen istekler başarılı sayılmaz; ölçüt yine geçerlidir.
                }
                return null;
            }));
        }
        baslat.countDown();
        for (Future<?> is : isler) {
            is.get(60, TimeUnit.SECONDS);
        }
        havuz.shutdown();

        long kayitSayisi = accountService.getTransactionHistory(no).stream()
                .filter(t -> t.getType() == TransactionType.DEPOSIT && t.getStatus() == TransactionStatus.SUCCESS)
                .count();
        assertTrue(basarili.get() > 0, "Hiçbir yatırma başarılı olmadı");
        assertEquals(basarili.get(), kayitSayisi, "Başarılı istek sayısı ile SUCCESS kayıt sayısı eşleşmeli");
        double beklenen = 1_000.0 + basarili.get() * TUTAR;
        double gercek = accountService.getAccount(no).getBalance();
        assertEquals(beklenen, gercek, 0.001,
                "Güncelleme kaybı: " + basarili.get() + " başarılı yatırma, beklenen " + beklenen
                        + " TL, gerçekleşen " + gercek + " TL");
    }
}
