# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** Oğuzhan Özbay\
**Öğrenci No:** 24010903060\
**Tarih:** 18 Aralık 2026\
**Kısım 1 Repo URL (BankAccount):**\
<https://github.com/oguzhan-ozbay/bil002-bankaccount-24010903060>\
**Kısım 2 Repo URL (Selenium + Cucumber):**\
<https://github.com/oguzhan-ozbay/bil002-selenium-cucumber-24010903060>

> Bu rapor BYS üzerinden teslim edilir (son tarih 18 Aralık 2026 Cuma). Bölüm 1–10 Kısım 1'i, en sondaki
> Kısım 2 başlığı ise Selenium/Cucumber çalışmasını kapsamaktadır.

---

# KISIM 1 — BankAccount API Testleri

Bu kısımda kasıtlı hatalar içeren BankAccount API'si statik analiz, kara kutu, beyaz kutu, TDD, BDD, entegrasyon,
performans ve canlı servis testleriyle sınanmaktadır. Doğru davranışın tek referansı `docs/GEREKSINIMLER.md`
belgesidir. Kasıtlı bir hatayı yakalayan her test `@Tag("hata")` (JUnit) ya da `@hata` (Cucumber) ile işaretlenmiştir.
Böylece CI pipeline'ındaki zorunlu adım yeşil kalmakta, hatayı yakalayan testler ise ayrı adımda kırmızı olarak
raporlanmaktadır.

| Test sınıfı / dosya | Paket | Test sayısı | `hata` etiketli |
|---------------------|-------|------------:|----------------:|
| `AccountServiceBlackBoxTest` | `blackbox` | 74 koşu (61 metot) | 16 |
| `AccountServiceWhiteBoxTest` | `whitebox` | 49 | 13 |
| `TransactionServiceWhiteBoxTest` | `whitebox` | 3 | 0 |
| `EsZamanliIslemTest` | `whitebox` | 1 | 1 |
| `HesapOzetiTddTest` | `tdd` | 4 | 0 |
| `AccountControllerIntegrationTest` | `integration` | 36 | 7 |
| `TransactionControllerIntegrationTest` | `integration` | 10 | 2 |
| 5 feature dosyası (+ örnek) | `bdd` | 52 senaryo koşusu | 15 |

> Sayılar `mvn test` çıktısıyla doğrulanmıştır: `Tests run: 229, Failures: 54`. Kırmızı 54 testin tamamı `hata`
> etiketlidir. `mvn test -DexcludedGroups=hata` → `Tests run: 175, Failures: 0` (BUILD SUCCESS),
> `mvn test -Dgroups=hata` → `Tests run: 54, Failures: 54`.

---

## 1. Statik Test Sonuçları

Statik test iki yoldan yapılmaktadır. Checkstyle ile kodlama standardı otomatik olarak denetlenmekte, ardından
`service`, `controller` ve `model` paketleri kod incelemesiyle (SonarLint kurallarına göre) gözden geçirilmektedir.
Kod incelemesi kodu çalıştırmadan altı hatanın kök nedenini göstermiş, bu hatalar daha sonra dinamik testlerle
kanıtlanmıştır.

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | Checkstyle (`mvn checkstyle:check`) | tüm `src/main` | 0 ihlal (`You have 0 Checkstyle violations`) | — | Kod, şablondaki `checkstyle.xml` standardına uygundur. Kasıtlı hatalar stil değil mantık hatası olduğu için Checkstyle bunları göstermez |
| 2 | Kod incelemesi (SonarLint `java:S1172`) | `AccountService.java` `validateTransferParties(source, target)` | Kullanılmayan metot parametresi (`target`) | Yüksek | Hedef hesabın durumu hiç kontrol edilmemektedir → **H-07** |
| 3 | Kod incelemesi (SonarLint `java:S2184`) | `AccountService.java` `calculateInterest` | Tam sayı bölmesi sonucu `double`'a atanıyor (`longValue() * oran / 100 / 12`) | Kritik | Kuruşlar kaybolmaktadır → **H-11** |
| 4 | Kod incelemesi (SonarLint `java:S2245`) | `AccountService.java` `generateAccountNumber` | Benzersizlik kontrolü olmadan `Random` ile numara üretimi | Orta | `accountNumber` sütununda `unique` kısıtı da yoktur → **H-14** |
| 5 | Kod incelemesi | `AccountService.java` `withdraw` | `deposit` `requireActive()` çağırırken `withdraw` çağırmıyor | Yüksek | → **H-03** |
| 6 | Kod incelemesi | `AccountService.java` `closeAccount` | Bakiye koşulu yok | Kritik | → **H-10** |
| 7 | Kod incelemesi | `AccountController.java` `getAccount` | `orElse(ResponseEntity.ok(null))` | Orta | Bulunamayan hesap 200 dönmektedir → **H-13** |
| 8 | Kod incelemesi | `Account.java` | `@Version` alanı ya da satır kilidi yok, bakiye "oku → hesapla → yaz" | Kritik | Eşzamanlı isteklerde güncelleme kaybı → **H-15** |
| 9 | Kod incelemesi | `Account.java`, `Transaction.java` | Para tutarı için `Double` kullanımı | Düşük | Kayan nokta yuvarlama riski. Gereksinim G-2 `Double`'a izin verdiği için hata olarak raporlanmamıştır |

---

## 2. Kara Kutu Test Vakaları

Kara kutu testleri kaynak koda bakılmadan, yalnızca Gereksinimler belgesinden türetilmiştir ve
`src/test/java/tr/edu/sakarya/bil002/blackbox/AccountServiceBlackBoxTest.java` dosyasında yer almaktadır. Her testin
`@DisplayName` değeri test ID'siyle başlamaktadır, bu sayede aşağıdaki tablolar test metotlarıyla birebir
eşleşmektedir. Beklenen istisna sınıfı Gereksinimler §7'deki HTTP kodu eşlemesine göre seçilmiştir
(400 → `IllegalArgumentException`, 404 → `AccountNotFoundException`, 409 → `InvalidAccountStateException`,
422 → `InsufficientBalanceException` / `LimitExceededException`).

### 2.1 Denklik Sınıfı Tablosu

Tutar, hesap türü, hesap durumu, sahip adı ve başlangıç bakiyesi için geçerli ve geçersiz sınıflar belirlenmiş,
her sınıftan bir temsilci değer seçilmiştir.

| Test ID | Test metodu | Giriş | Beklenen | Gerçekleşen | Sonuç |
|---------|-------------|-------|----------|-------------|-------|
| EP-01 | `deposit_gecerliMiktar_basarili` | ACTIVE, 1000 TL, yatır 500 | bakiye 1500 | bakiye 1500 | ✔ |
| EP-02 | `deposit_sifirMiktar_reddedilmeli` | yatır 0 | 400 / reddedilir (R-2.2) | kabul edildi | ✘ H-02 |
| EP-03 | `deposit_negatifMiktar_reddedilmeli` | yatır -100 | reddedilir, bakiye değişmez | reddedildi | ✔ |
| EP-04 | `deposit_dondurulmusHesap_reddedilmeli` | FROZEN, yatır 100 | 409 | 409 | ✔ |
| EP-05 | `deposit_kapaliHesap_reddedilmeli` | CLOSED, yatır 100 | 409 | 409 | ✔ |
| EP-06 | `createAccount_gecerliPremium_aktifAcilir` | "PREMIUM", 1000 | ACTIVE, 10 haneli no | ACTIVE, 10 haneli no | ✔ |
| EP-07 | `createAccount_gecersizAd_reddedilmeli` | ad = null, "", "   " | 400 (R-1.1) | 400 | ✔ |
| EP-08 | `createAccount_gecersizTur_reddedilmeli` | tür = null, "", "standard", "Premium", "GOLD" | 400 (R-1.2) | 400 | ✔ |
| EP-09 | `createAccount_nullBaslangicBakiyesi_sifirOlur` | initialBalance = null | bakiye 0 (R-1.3) | 0 | ✔ |
| EP-10 | `createAccount_negatifBaslangicBakiyesi_reddedilmeli` | initialBalance = -500 | 400 (R-1.4) | hesap açıldı | ✘ H-01 |
| EP-11 | `createAccount_islemKaydiOlusmaz` | yeni hesap | işlem geçmişi boş (R-1.7) | boş | ✔ |
| EP-12 | `withdraw_dondurulmusHesap_reddedilmeli` | FROZEN, çek 100 | 409 (R-3.3) | çekim yapıldı | ✘ H-03 |
| EP-13 | `withdraw_kapaliHesap_durumHatasiVermeli` | CLOSED, çek 50 | 409 (R-3.3) | 422 (yetersiz bakiye) | ✘ H-03 |
| EP-14 | `withdraw_negatifMiktar_reddedilmeli` | çek -10 | 400 | 400 | ✔ |
| EP-15 | `withdraw_olmayanHesap_bulunamadi` | olmayan hesap | 404 (R-3.1) | 404 | ✔ |
| EP-16 | `interest_standart12000_dogru` | STANDARD 12.000 | 12.030,00 | 12.030,00 | ✔ |
| EP-17 | `interest_standart1000_kurusHassasiyeti` | STANDARD 1.000 | 1.002,50 (R-8.3) | 1.002,00 | ✘ H-11 |
| EP-18 | `interest_premium1000_kurusHassasiyeti` | PREMIUM 1.000 | 1.004,17 (R-8.3) | 1.004,00 | ✘ H-11 |
| EP-19 | `interest_dondurulmusHesap_reddedilmeli` | FROZEN | 409 (R-8.1) | 409 | ✔ |
| EP-20 | `history_sirali_veKapaliHesaptaSorgulanir` | yatır + çek | en yeni ilk (R-9.3) | en yeni ilk | ✔ |
| EP-21 | `history_olmayanHesap_bulunamadi` | olmayan hesap | 404 (R-9.1) | 404 | ✔ |

### 2.2 Sınır Değer Analizi Tablosu

Sınırların altı, kendisi ve üstü kuruş (0,01 TL) adımıyla test edilmiştir. Limitler Gereksinimler §3'e göre
kapsayıcıdır.

| Test ID | Test metodu | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---------|-------------|----------|-------|-------------|----------|-------------|-------|
| BVA-01 | `deposit_sifirTL_sinirDegeri` | yatırma tutarı | 0 (hariç) | 0,00 | reddedilir | kabul | ✘ H-02 |
| BVA-02 | `deposit_birKurus_minimumGecerli` | yatırma tutarı | 0 | 0,01 | kabul | kabul | ✔ |
| BVA-03 | `deposit_standartMaksimum_10000TL` | STANDARD yatırma | 10.000 | 10.000,00 | kabul | kabul | ✔ |
| BVA-04 | `deposit_standartMaksimumuAsan_10001TL` | STANDARD yatırma | 10.000 | 10.000,01 | 422 | 422 | ✔ |
| BVA-05 | `deposit_premiumMaksimum_50000TL` | PREMIUM yatırma | 50.000 | 50.000,00 | kabul | kabul | ✔ |
| BVA-06 | `deposit_premiumMaksimumuAsan` | PREMIUM yatırma | 50.000 | 50.000,01 | 422 | 422 | ✔ |
| BVA-07 | `withdraw_tamBakiye_cekilebilmeli` | çekim / bakiye | bakiye (dahil) | 500 / 500 | kabul, bakiye 0 | 422 | ✘ H-04 |
| BVA-08 | `withdraw_bakiyedenBirKurusAz_basarili` | çekim / bakiye | bakiye | 499,99 / 500 | kabul | kabul | ✔ |
| BVA-09 | `withdraw_bakiyedenFazla_reddedilmeli` | çekim / bakiye | bakiye | 500,01 / 500 | 422 | 422 | ✔ |
| BVA-10 | `withdraw_standartGunlukLimit_tamSinir` | STANDARD günlük toplam | 5.000 | 3.000 + 2.000 | kabul | kabul | ✔ |
| BVA-11 | `withdraw_standartGunlukLimit_asim` | STANDARD günlük toplam | 5.000 | 5.000 + 0,01 | 422 | 422 | ✔ |
| BVA-12 | `withdraw_premiumGunlukLimit_tamSinir` | PREMIUM günlük toplam | 20.000 | 15.000 + 5.000 | kabul | 422 | ✘ H-05 |
| BVA-13 | `withdraw_premiumGunlukLimit_asim` | PREMIUM günlük toplam | 20.000 | 20.000,01 | 422 | 422 | ✔ |
| BVA-14 | `createAccount_sifirBaslangicBakiyesi_kabul` | initialBalance | 0 (dahil) | 0 | kabul | kabul | ✔ |
| BVA-15 | `createAccount_eksiBirKurus_reddedilmeli` | initialBalance | 0 | -0,01 | 400 | kabul | ✘ H-01 |
| BVA-16 | `transfer_tamBakiye_basarili` | transfer / bakiye | bakiye (dahil) | 300 / 300 | kabul | kabul | ✔ |
| BVA-17 | `interest_sifirBakiye_sifirFaiz` | faiz bakiyesi | 0 | 0 | faiz 0 | 0 | ✔ |

### 2.3 Karar Tablosu

İki karar tablosu hazırlanmıştır. İlki transfer kurallarını (kaynak/hedef durumu × aynı hesap × bakiye yeterliliği),
ikincisi limit kurallarını (hesap türü × tutar) kapsamaktadır.

**Transfer kuralları** (`transfer_*` metotları)

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 | K8 | K9 |
|---------------|----|----|----|----|----|----|----|----|----|
| Koşul: tutar > 0 | E | E | E | E | E | E | E | E | H |
| Koşul: iki hesap da mevcut | E | E | E | E | E | E | E | H (hedef) | — |
| Koşul: kaynak ACTIVE | E | H (FROZEN) | H (CLOSED) | E | E | E | E | E | — |
| Koşul: hedef ACTIVE | E | E | E | H (FROZEN) | H (CLOSED) | E | E | — | — |
| Koşul: kaynak ≠ hedef | E | E | E | E | E | H | E | E | — |
| Koşul: tutar ≤ kaynak bakiye | E | — | — | — | — | E | H | — | — |
| Eylem: transfer yapılır | X | | | | | | | | |
| Eylem: reddedilir (kod) | | 409 | 409 | 409 | 409 | 400 | 422 | 404 | 400 |
| Test ID | DT-01 | DT-02 | DT-03 | DT-04 | DT-05 | DT-06 | DT-07 | DT-08 | DT-09 |
| Sonuç | ✔ | ✔ | ✔ | ✘ H-07 | ✘ H-07 | ✘ H-08 | ✔ | ✔ | ✔ |

Ek olarak DT-10 (`transfer_gunlukCekimLimitineDahilDegil`) transferin günlük çekim limitine dahil edilmediğini
(R-4.8) doğrulamaktadır ve geçmektedir.

**Limit kuralları** (`depositLimit_kararTablosu`, `withdrawLimit_kararTablosu`, parametreli)

| Koşul / Eylem | L1 | L2 | L3 | L4 | L5 | L6 | L7 | L8 | L9 |
|---------------|----|----|----|----|----|----|----|----|----|
| Koşul: işlem | yatırma | yatırma | yatırma | yatırma | yatırma | çekim | çekim | çekim | çekim |
| Koşul: hesap türü | STD | STD | PRE | PRE | PRE | STD | STD | PRE | PRE |
| Koşul: tutar | 10.000 | 10.000,01 | 10.000,01 | 50.000 | 50.000,01 | 5.000 | 5.000,01 | 5.000,01 | 20.000,01 |
| Eylem: kabul | X | | X | X | | X | | X | |
| Eylem: 422 | | X | | | X | | X | | X |
| Sonuç | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |

PREMIUM için tam 20.000 TL çekim satırı (kabul beklenir) ayrı bir test olarak (BVA-12) yazılmıştır, çünkü bu satır
hatayı yakalamakta ve `hata` etiketi taşımaktadır.

### 2.4 Durum Geçiş Tablosu

Gereksinimler §4.2 tablosundaki 11 satırın tamamı geçerli ve geçersiz geçişler olarak test edilmiştir.

| Test ID | Test metodu | Başlangıç Durumu | Olay | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---------|-------------|------------------|------|----------------|-------------------|-------|
| ST-01 | `hesap_aktiftenDonduruldu` | ACTIVE | freeze | FROZEN | FROZEN | ✔ |
| ST-02 | `hesap_aktifHesapCozulemez` | ACTIVE | unfreeze | ACTIVE (409) | ACTIVE (409) | ✔ |
| ST-03 | `hesap_aktiftenKapali` | ACTIVE, bakiye 0 | close | CLOSED | CLOSED | ✔ |
| ST-04 | `hesap_bakiyeliAktifHesapKapatilamaz` | ACTIVE, bakiye 750 | close | ACTIVE (409) | CLOSED | ✘ H-10 |
| ST-05 | `hesap_dondurulmusTekrarDondurulamaz` | FROZEN | freeze | FROZEN (409) | FROZEN (200) | ✘ H-09 |
| ST-06 | `hesap_donduruldutanAktife` | FROZEN | unfreeze | ACTIVE | ACTIVE | ✔ |
| ST-07 | `hesap_dondurulmusHesapKapatma_bakiyeSifirsa` | FROZEN, bakiye 0 | close | CLOSED | CLOSED | ✔ |
| ST-08 | `hesap_bakiyeliDondurulmusHesapKapatilamaz` | FROZEN, bakiye 300 | close | FROZEN (409) | CLOSED | ✘ H-10 |
| ST-09 | `hesap_kapaliHesapDondurulamaz` | CLOSED | freeze | CLOSED (409) | CLOSED (409) | ✔ |
| ST-10 | `hesap_kapaliHesapYenidenAcilamaz` | CLOSED | unfreeze | CLOSED (409) | CLOSED (409) | ✔ |
| ST-11 | `hesap_kapaliHesapTekrarKapatilamaz` | CLOSED | close | CLOSED (409) | CLOSED (409) | ✔ |

---

## 3. Beyaz Kutu Test Sonuçları

Beyaz kutu testleri `AccountService` ve `TransactionService` kaynak kodundaki her `if` / `else` dalı ve her
koşul için yazılmıştır (`AccountServiceWhiteBoxTest`, `TransactionServiceWhiteBoxTest`, `EsZamanliIslemTest`).
Zamana bağlı kural (H-06) için gerçek bir gün beklenmemiş, testin başlangıç verisine dünkü tarihli bir çekim
kaydı doğrudan `TransactionRepository` ile yazılmıştır. Hesap numarası çakışması (H-14) ise `Random` üreteci
sabit değer döndüren bir üreteçle değiştirilerek (hata enjeksiyonu) zorlanmıştır.

![JaCoCo raporu](img/jacoco.png)
![JaCoCo service paketi](img/jacoco-service.png)

**Branch Coverage (service paketi):** %100 (52 / 52 dal; `AccountService` 48/48, `TransactionService` 4/4)\
**Statement / Instruction Coverage (service paketi):** %100 (670 / 670 komut, 132 / 132 satır)\
**Proje geneli:** dal %96, komut %89 (kalan eksikler `dto`/`model` erişim metotları, `GlobalExceptionHandler.handleOther` ve `main` metodu)\
**Ham veri:** [`docs/kapsama/jacoco.csv`](kapsama/jacoco.csv)

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|-------|-------------|-------------|--------------|
| `createAccount` | `ownerName == null` true | WB-01 `createAccount_adNull` | ✔ |
| `createAccount` | `ownerName.isBlank()` true / false | WB-02 `createAccount_adBosluk`, WB-05 | ✔ |
| `createAccount` | `!STANDARD && !PREMIUM` true | WB-03 `createAccount_gecersizTur` | ✔ |
| `createAccount` | tür STANDARD (kısa devre) / PREMIUM | WB-05 / WB-04 | ✔ |
| `createAccount` | `initialBalance != null` true / false | WB-05 / WB-04 | ✔ |
| `getAccount` | `orElseThrow` (bulunamadı) | WB-07 `getAccount_bulunamadi` | ✔ |
| `deposit` | `amount == null` / `amount < 0` / geçerli | WB-09 / WB-10 / WB-13 | ✔ |
| `requireActive` | `status != ACTIVE` true / false | WB-11 / WB-13 | ✔ |
| `checkDepositLimit` | PREMIUM / STANDARD ve `amount > limit` true / false | WB-12, WB-13, WB-14 | ✔ |
| `withdraw` | `amount == null` / `amount <= 0` / geçerli | WB-16 / WB-17 / WB-20 | ✔ |
| `ensureSufficientBalance` | `amount >= balance` true / false | WB-18 / WB-20 | ✔ |
| `checkDailyWithdrawalLimit` | PREMIUM ve `total >= limit` true / false | WB-21 / WB-22 | ✔ |
| `checkDailyWithdrawalLimit` | STANDARD ve `total > limit` true / false | WB-19 / WB-20 | ✔ |
| `transfer` | `amount == null` / `amount <= 0` | WB-27 / WB-28 | ✔ |
| `transfer` | kaynak bulunamadı | WB-29 | ✔ |
| `validateTransferParties` | `source != ACTIVE` true / false | WB-30 / WB-32 | ✔ |
| `transfer` | `source.balance < amount` true / false | WB-31 / WB-32 | ✔ |
| `freezeAccount` | `status == CLOSED` true / false | WB-35 / WB-36 | ✔ |
| `unfreezeAccount` | `status != FROZEN` true / false | WB-38 / WB-39 | ✔ |
| `closeAccount` | `status == CLOSED` true / false | WB-40 / WB-41 | ✔ |
| `calculateInterest` | `requireActive` true / PREMIUM / STANDARD | WB-43 / WB-45 / WB-44 | ✔ |
| `TransactionService.summarize` | `type == X && status == SUCCESS` true / false | TDD-02, WB-52 | ✔ |
| `TransactionService.getDailyWithdrawalTotal` | yalnızca SUCCESS WITHDRAWAL toplanır | WB-51 | ✔ |

**Kapsanamayan dallar ve nedenleri.** `service` paketinde kapsanamayan bir dal beklenmemektedir. Tek dikkat
çeken nokta `TransactionService.summarize()` içindeki `status == SUCCESS` koşulunun false dalıdır. Uygulama hiçbir
zaman FAILED kaydı üretmediği için (H-12) bu dal normal akışla tetiklenememektedir ve WB-52'de FAILED kayıt test
verisi olarak repoya doğrudan yazılarak kapsanmıştır. JaCoCo raporunda `service` paketinde kırmızı ya da sarı
(kısmen kapsanan) dal kalmamıştır. Proje genelindeki tek kapsanmayan dallar `exception` paketindeki
`GlobalExceptionHandler.handleOther` içindeki `ErrorResponse` kontrolüdür (2 dal). Bu dallar yalnızca beklenmeyen
bir sunucu hatasında çalışır ve servis katmanı dışında kaldığı için hedefe dahil değildir.

Beyaz kutu bakışıyla bulunan ve kara kutu testlerinin tek başına gösteremediği hatalar şunlardır. H-06 (günlük
limitin önceki günleri de toplaması) zamanın kontrol edilmesini, H-14 (hesap numarası çakışması) rastgele
üretecin kontrol edilmesini, H-15 (güncelleme kaybı) ise kodda kilit ya da `@Version` bulunmadığının görülmesini
gerektirmiştir.

---

## 4. TDD Uygulaması

TDD için ödev rehberindeki ilk öneri seçilmiş ve hesap özeti endpoint'i Kırmızı → Yeşil → Yeniden Düzenleme
döngüsüyle eklenmiştir. Mevcut kasıtlı hataların hiçbiri düzeltilmemiştir.

**Özellik:** `GET /api/accounts/{accountNumber}/summary` → `{ accountNumber, totalDeposited, totalWithdrawn,
transactionCount }`. `totalDeposited` başarılı DEPOSIT tutarlarının, `totalWithdrawn` başarılı WITHDRAWAL
tutarlarının toplamıdır. `transactionCount` işlem geçmişindeki tüm kayıtların sayısıdır. Hesap yoksa 404 döner.

**Kırmızı (Red).** Önce `src/test/java/.../tdd/HesapOzetiTddTest.java` yazılmıştır (TDD-01 … TDD-04). Endpoint
olmadığı için TDD-01, TDD-02 ve TDD-03 `Status expected:<200> but was:<404>` hatasıyla kırmızıdır. TDD-04
(olmayan hesap → 404) Spring'in eşleşmeyen yol için zaten 404 döndürmesi nedeniyle bu aşamada da geçmektedir.

```text
$ git checkout 4352054 && mvn test -Dtest=HesapOzetiTddTest
[ERROR] Tests run: 4, Failures: 3, Errors: 0, Skipped: 0 <<< FAILURE! -- in tr.edu.sakarya.bil002.tdd.HesapOzetiTddTest
[ERROR] tr.edu.sakarya.bil002.tdd.HesapOzetiTddTest.ozet_transferVeFaiz_toplamlaraGirmez <<< FAILURE!
java.lang.AssertionError: Status expected:<200> but was:<404>
[ERROR] Failures:
[ERROR]   HesapOzetiTddTest.ozet_islemsizHesap_sifirlarDoner:42 Status expected:<200> but was:<404>
[ERROR]   HesapOzetiTddTest.ozet_transferVeFaiz_toplamlaraGirmez:73 Status expected:<200> but was:<404>
[ERROR]   HesapOzetiTddTest.ozet_yatirmaVeCekim_toplanir:58 Status expected:<200> but was:<404>
[ERROR] Tests run: 4, Failures: 3, Errors: 0, Skipped: 0
[INFO] BUILD FAILURE
```

Yeşil commit'te (`git checkout 4fb32c8`) aynı komut `Tests run: 4, Failures: 0, Errors: 0` ve `BUILD SUCCESS`
vermektedir.

**Yeşil (Green).** Testi geçiren en küçük değişiklik yapılmıştır. `AccountSummary` record'u, `AccountService.getSummary()`
metodu (toplamlar işlem geçmişi üzerinden stream ile hesaplanır) ve `AccountController`'a `@GetMapping("/{accountNumber}/summary")`
eklenmiştir.

**Yeniden düzenleme (Refactor).** Toplama mantığı işlem verisinin sahibi olan `TransactionService.summarize()`
metoduna taşınmış ve iki tekrarlı stream tek bir `sumSuccessful(history, type)` yardımcısında birleştirilmiştir.
`AccountService.getSummary()` yalnızca hesabın varlığını doğrulayıp çağrıyı devretmektedir. Testler değişmeden
yeşil kalmıştır.

**İlgili commit'ler:**

| Adım | Commit mesajı | Hash |
|------|---------------|------|
| Red | `test(red): hesap özeti için başarısız test` | `4352054` |
| Green | `feat(green): hesap özeti endpoint'i` | `4fb32c8` |
| Refactor | `refactor: özet hesaplamasını TransactionService'e taşı` | `b3cd9fa` |

---

## 5. BDD Senaryoları

Senaryolar iş diliyle (Gherkin, İngilizce anahtar kelimeler ve Türkçe adımlar) yazılmış ve
`src/test/resources/features/` altında beş dosyada toplanmıştır. Adım tanımları `tr.edu.sakarya.bil002.bdd`
paketindedir. Senaryolar arasında paylaşılan adımlar (hesap oluşturma, ret gerekçesi, bakiye kontrolü)
`OrtakAdimlar` sınıfında bir kez tanımlanmış, diğer adım sınıfları bu sınıfı cucumber-spring ile enjekte
etmektedir. Hatayı yakalayan örnek satırları ayrı bir `@hata Examples:` bloğuna ayrılmıştır, böylece aynı
Scenario Outline'ın geçen satırları CI'da çalışmaya devam etmektedir.

| Feature Dosyası | Senaryo Sayısı (koşu) | Açıklama | Sonuç |
|-----------------|----------------------|----------|-------|
| `para_cekme.feature` | 6 senaryo + 1 Outline (6 örnek) = 12 | Kısmi/tam çekim, yetersiz bakiye, sıfır tutar, dondurulmuş hesap, FAILED kaydı, günlük limit tablosu | 8 ✔, 4 ✘ (H-03, H-04, H-05, H-12) |
| `transfer.feature` | 5 senaryo + 1 Outline (4 örnek) = 9 | Başarılı transfer, tam bakiye, yetersiz bakiye, olmayan hesap, kendine transfer, kaynak/hedef durumu | 6 ✔, 3 ✘ (H-07, H-08) |
| `hesap_durumu.feature` | 1 senaryo + 1 Outline (11 örnek) = 12 | §4.2 durum geçiş tablosunun tamamı | 9 ✔, 3 ✘ (H-09, H-10) |
| `faiz.feature` | 2 senaryo + 1 Outline (6 örnek) = 8 | Dondurulmuş hesap, INTEREST kaydı, R-8.3 örnek tablosu | 5 ✔, 3 ✘ (H-11) |
| `hesap_acma.feature` | 2 senaryo + 1 Outline (7 örnek) = 9 | Geçerli açılış, bakiyesiz açılış, ad/tür/bakiye kuralları | 7 ✔, 2 ✘ (H-01) |
| `ornek_senaryo.feature` (şablon) | 2 | Örnek yatırma senaryoları | 2 ✔ |

`mvn test` sonrasında üretilen `target/cucumber-report.html` raporu 52 senaryo koşusundan 37'sinin geçtiğini,
`@hata` etiketli 15 koşunun kırmızı olduğunu göstermektedir. Kırmızıların tamamı yukarıdaki tabloda belirtilen
hata örnekleridir.

![Cucumber raporu](img/cucumber.png)

---

## 6. Entegrasyon ve API Testleri

Entegrasyon testleri `MockMvc` ile HTTP katmanından veritabanına kadar tüm akışı doğrulamaktadır
(`AccountControllerIntegrationTest`, `TransactionControllerIntegrationTest`). Her endpoint için en az bir başarılı
ve bir hatalı istek bulunmaktadır. Hata yanıtlarında §7'deki JSON formatı (`timestamp`, `status`, `error`,
`message`, `path`) da kontrol edilmektedir. Postman koleksiyonu `docs/postman/bankaccount.postman_collection.json`
dosyasındadır. Koleksiyon `pm.test(...)` doğrulamaları içermekte ve hesap numarasını `hesapNo` / `hedefNo` ortam
değişkenleriyle istekler arasında taşımaktadır. Yerel ve canlı ortam için iki ayrı environment dosyası
(`yerel.postman_environment.json`, `canli.postman_environment.json`) bulunmaktadır.

### 6.1 MockMvc testleri

Aşağıdaki tablo MockMvc testlerini endpoint bazında listelemektedir.

| Test ID | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---------|-------|----------|--------------|-----------------|-------|
| API-01 | POST | `/api/accounts` | 201 | 201 | ✔ |
| API-02 | POST | `/api/accounts` (tür GOLD, §7 formatı) | 400 | 400 | ✔ |
| API-03 | POST | `/api/accounts` (bozuk JSON) | 400 | 400 | ✔ |
| API-04 | POST | `/api/accounts` (ad eksik) | 400 | 400 | ✔ |
| API-05 | POST | `/api/accounts` (initialBalance -500) | 400 | 201 | ✘ H-01 |
| API-06 | GET | `/api/accounts` | 200 | 200 | ✔ |
| API-07 | GET | `/api/accounts/{no}` | 200 | 200 | ✔ |
| API-08 | GET | `/api/accounts/{olmayan}` | 404 | 200 (boş gövde) | ✘ H-13 |
| API-09 | POST | `/{no}/deposit` | 200 | 200 | ✔ |
| API-10 | POST | `/{no}/deposit` (amount yok) | 400 | 400 | ✔ |
| API-11 | POST | `/{olmayan}/deposit` | 404 | 404 | ✔ |
| API-12 | POST | `/{no}/deposit` (FROZEN) | 409 | 409 | ✔ |
| API-13 | POST | `/{no}/deposit` (10.000,01) | 422 | 422 | ✔ |
| API-14 | POST | `/{no}/deposit` (amount 0) | 400 | 200 | ✘ H-02 |
| API-15 | POST | `/{no}/withdraw` | 200 | 200 | ✔ |
| API-16 | POST | `/{no}/withdraw` (yetersiz) | 422 | 422 | ✔ |
| API-17 | POST | `/{no}/withdraw` (-1) | 400 | 400 | ✔ |
| API-18 | POST | `/{olmayan}/withdraw` | 404 | 404 | ✔ |
| API-19 | POST | `/{no}/withdraw` (FROZEN) | 409 | 200 | ✘ H-03 |
| API-20 | POST | `/{no}/freeze` | 200 | 200 | ✔ |
| API-21 | POST | `/{no}/freeze` (CLOSED) | 409 | 409 | ✔ |
| API-22 | POST | `/{no}/freeze` (zaten FROZEN) | 409 | 200 | ✘ H-09 |
| API-23 | POST | `/{olmayan}/freeze` | 404 | 404 | ✔ |
| API-24 | POST | `/{no}/unfreeze` | 200 | 200 | ✔ |
| API-25 | POST | `/{no}/unfreeze` (ACTIVE) | 409 | 409 | ✔ |
| API-26 | POST | `/{olmayan}/unfreeze` | 404 | 404 | ✔ |
| API-27 | POST | `/{no}/close` (bakiye 0) | 200 | 200 | ✔ |
| API-28 | POST | `/{no}/close` (zaten CLOSED) | 409 | 409 | ✔ |
| API-29 | POST | `/{no}/close` (bakiye 750) | 409 | 200 | ✘ H-10 |
| API-30 | POST | `/{olmayan}/close` | 404 | 404 | ✔ |
| API-31 | POST | `/{no}/interest` | 200 | 200 | ✔ |
| API-32 | POST | `/{no}/interest` (FROZEN) | 409 | 409 | ✔ |
| API-33 | POST | `/{olmayan}/interest` | 404 | 404 | ✔ |
| API-34 | POST | `/{no}/interest` (PREMIUM 1.000 → 1.004,17) | 200 + doğru bakiye | 200, 1.004,00 | ✘ H-11 |
| API-35 | GET | `/{no}/transactions` | 200, sıralı | 200, sıralı | ✔ |
| API-36 | GET | `/{olmayan}/transactions` | 404 | 404 | ✔ |
| API-37 | POST | `/api/transactions/transfer` | 200 | 200 | ✔ |
| API-38 | POST | `/api/transactions/transfer` (toAccount yok) | 400 | 400 | ✔ |
| API-39 | POST | `/api/transactions/transfer` (amount 0) | 400 | 400 | ✔ |
| API-40 | POST | `/api/transactions/transfer` (olmayan hedef) | 404 | 404 | ✔ |
| API-41 | POST | `/api/transactions/transfer` (kaynak FROZEN) | 409 | 409 | ✔ |
| API-42 | POST | `/api/transactions/transfer` (yetersiz) | 422 | 422 | ✔ |
| API-43 | POST | `/api/transactions/transfer` (aynı hesap) | 400 | 200 | ✘ H-08 |
| API-44 | POST | `/api/transactions/transfer` (hedef FROZEN) | 409 | 200 | ✘ H-07 |
| API-45 | GET | `/api/transactions/{no}` | 200 | 200 | ✔ |
| API-46 | GET | `/api/transactions/{olmayan}` | 404 | 404 | ✔ |
| TDD-01…04 | GET | `/{no}/summary` | 200 / 404 | 200 / 404 | ✔ |

### 6.2 Canlı Servis Kabul ve Keşif Testi

Postman koleksiyonu `BIL002-Canli` ortamıyla (`baseUrl = https://lab.mykucukkara.com/s/<TOKEN>`) 18 Aralık 2026'da
Postman'in komut satırı koşucusu newman ile canlı servise karşı çalıştırılmıştır (`canli_testler.sh`). Koleksiyonun
dördüncü klasöründeki istekler gereksinime göre doğru davranışı doğrulamaktadır ve kasıtlı hataları gösterdikleri
için kırmızı olmaları beklenmektedir. Tam çıktı `docs/postman/sonuclar/canli-newman.txt` dosyasındadır.

Sonuç: 32 istek, 47 doğrulama, 10 kırmızı. 1–3. klasörlerdeki 38 doğrulamanın 36'sı geçmiştir. Geçmeyen iki doğrulama
TDD ile eklenen `GET /{no}/summary` isteğine aittir. Canlı servis şablondaki kodu çalıştırdığı ve bu özellik yalnızca
bu repoda eklendiği için canlıda 404 dönmesi beklenen bir durumdur, uygulama hatası değildir. Dördüncü klasördeki
8 hata isteğinin 8'i de beklendiği gibi kırmızıdır.

![newman canlı çalıştırma](img/postman-canli.png)

| İstek | Beklenen | Canlıda gerçekleşen | İlgili hata |
|-------|----------|---------------------|-------------|
| `[H-13]` GET olmayan hesap | 404 | 200, boş gövde | H-13 |
| `[H-02]` 0 TL yatırma | 400 | 200, DEPOSIT kabul edildi (bakiye 1.000 değişmedi) | H-02 |
| `[H-01]` negatif başlangıç bakiyesi | 400 | 201, bakiyesi -500 TL olan hesap açıldı | H-01 |
| `[H-08]` aynı hesaba transfer | 400 | 200 "Transfer başarılı" | H-08 |
| `[H-11]` faiz 1.000 → 1.002,50 | 1.002,50 | 1.002,00 | H-11 |
| `[H-09]` tekrar dondurma | 409 | 200 (ikinci dondurma da kabul edildi) | H-09 |
| `[H-03]` dondurulmuş hesaptan çekim | 409 | 200, FROZEN hesabın bakiyesi 300 → 290 TL | H-03 |
| `[H-10]` bakiyeli hesabı kapatma | 409 | 200, 1.002 TL bakiyeli hesap CLOSED oldu | H-10 |

Canlı servisteki kod yereldeki kodla aynı olduğu için tek istekle tekrarlanabilen hataların hepsi canlıda da
aynı biçimde görülmüştür. Yalnızca canlı servis ve gerçek yük altında anlamlı biçimde gösterilebilen bulgu H-15
(eşzamanlı isteklerde güncelleme kaybı) olup Bölüm 7'de ele alınmaktadır.

---

## 7. Performans Testi Sonuçları

Yük testi Apache JMeter ile canlı servise karşı yapılmıştır. Test planı `performans/bankaccount-yuk-testi.jmx`
dosyasındadır ve çalıştırma komutları `performans/README.md` içinde verilmiştir. Plan iki senaryodan ve bir
tutarlılık kontrolünden oluşmaktadır. S1'de 50 sanal kullanıcı 60 saniye boyunca aynı hesaba 10 TL yatırıp
bakiyeyi sorgulamaktadır. S2'de 50 sanal kullanıcı aynı iki hesap (A, B) arasında karşılıklı 1 TL transfer
yapmaktadır. Her istekten önce 100 ms düşünme süresi (`-Jbekleme`) bulunmaktadır, böylece paylaşılan sunucuya
gerçekçi bir kullanıcı yükü bindirilmektedir. Test sonunda yatırma hesabında "bakiye = 1.000 + başarılı DEPOSIT kayıtlarının toplamı" eşitliği,
transfer hesaplarında ise "A + B = 20.000" eşitliği kontrol edilmektedir.

![JMeter HTML raporu](img/jmeter.png)

| Senaryo | Kullanıcı Sayısı | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---------|-----------------:|-----------------------:|---------:|----------------------:|-------:|
| S1 — Para yatır 10 TL | 50 | 109,6 | 122 | 115,3 | 0,00 |
| S1 — Bakiye sorgula | 50 | 106,6 | 117 | 115,6 | 0,00 |
| S2 — Transfer A → B | 50 | 109,6 | 121 | 114,7 | 2,46 |
| S2 — Transfer B → A | 50 | 108,3 | 120 | 114,9 | 2,70 |
| **Toplam** (kurulum ve kontrol dahil 27.604 istek) | — | 108,6 | 117 | 224,6 | 1,30 |

Çalıştırma: 18 Aralık 2026, 15:31–15:33. Ham veri `performans/sonuclar/sonuc.csv`, HTML rapor
`performans/sonuclar/html/index.html`, konsol çıktısı `performans/sonuclar/konsol.txt`.

**Tutarlılık bulguları**

| Kontrol | Beklenen | Gerçekleşen |
|---------|----------|-------------|
| Yatırma hesabı bakiyesi | 1.000 + 6.921 × 10 = 70.210,00 TL | 56.080,00 TL (**14.130 TL kayıp**, 1.413 yatırma kayboldu, %20,4) |
| A + B toplamı | 20.000,00 TL | 20.059,00 TL (A = 9.925, B = 10.134; **59 TL fazla**) |

**Yorum.** Yanıt süreleri düşük ve kararlıdır: ortalama ~108 ms, 90. persentil 117–122 ms, medyan 104 ms. 90p'nin
ortalamaya bu kadar yakın olması belirgin bir kuyruklanma ya da kilit beklemesi olmadığını göstermektedir. En düşük
yanıt süresi 94 ms olduğu için sürenin büyük kısmı ağ gecikmesidir. Throughput, 100 ms düşünme süresiyle 50
kullanıcının ulaşabileceği üst sınıra yakındır (her istek ≈ 100 ms bekleme + 108 ms yanıt → ~240 istek/sn; ölçülen 224,6 istek/sn, ısınma süresi dahil), yani bu yükte sunucu
darboğaz oluşturmamıştır. Tek aykırılık transferlerde görülen 1.842 ms'lik en yüksek süre ve 99. persentilin
(210 ms) yükselmesidir. S1'de hiç hata yokken S2'deki hataların (%2,6, 356 istek) tamamı HTTP 500'dür. 403 ya da
"kapasite dolu" yanıtı alınmamıştır. Aynı plan yerelde çalıştırıldığında uygulama logunda karşılıklı (A→B ve B→A)
transferlerin satırları ters sırada kilitlemesinden kaynaklanan `Deadlock detected` hatası görülmüştür. Canlıdaki
500'lerin de aynı nedenden kaynaklandığı değerlendirilmektedir. Gereksinimler §7 bu durumu "beklenmeyen sunucu
hatası" olarak 500 ile eşlediği için ayrı bir hata numarası verilmemiş, ancak eşzamanlılık altında ortaya çıkan bir
kararlılık sorunu olarak not edilmiştir.

Asıl bulgu tutarlılık kontrolündedir. Yatırma senaryosunda 6.921 isteğin hepsi 200 dönmüş ve 6.921 DEPOSIT SUCCESS
kaydı oluşmuş, buna rağmen bakiye 14.130 TL eksik çıkmıştır. Transfer senaryosunda iki hesabın toplamı 59 TL artmıştır,
yani sistemde para kendiliğinden oluşmuştur (G-5, R-4.6). Kod incelemesinde `Account` varlığında `@Version` alanı ya da satır kilidi bulunmadığı ve
bakiyenin "oku → hesapla → yaz" biçiminde güncellendiği görülmüştür. Bu nedenle eşzamanlı yatırmalarda bazı
güncellemelerin kaybolması, yani son bakiyenin başarılı kayıtların toplamından düşük çıkması beklenmektedir
(H-15). Aynı durum yerelde `EsZamanliIslemTest` ile de ölçülmüştür: 400 eşzamanlı 10 TL yatırmanın tamamı başarılı
dönmesine rağmen bakiye beklenen 5.000 TL yerine yaklaşık 1.500 TL olmuştur (Bölüm 9, H-15). Test planı canlıdan
önce yerelde de denenmiştir (`performans/sonuclar/yerel-deneme-ozet.txt`). Bu denemede yatırma hesabında 15.000 TL
kayıp, transfer hesaplarında A + B = 20.023 TL ölçülmüş, karşılıklı transferlerde ise veritabanı kilitlenmesi
(H2 "Deadlock detected") nedeniyle isteklerin yaklaşık %1,6'sı 500 dönmüştür. Yerel sonuçlar yalnızca planın
doğrulanması içindir, tablodaki değerler canlı servisten alınmıştır. Canlıda ölçülen 14.130 TL kayıp ve 59 TL
fazlalık H-15'i gerçek dağıtım ortamında ve HTTP üzerinden kanıtlamaktadır.

---

## 8. CI/CD Pipeline

Pipeline şablondaki `.github/workflows/ci.yml` dosyasıyla `main` ve `develop` dallarına yapılan her push'ta
çalışmaktadır ve hiçbir adımı değiştirilmemiştir. Checkstyle ve `hata` etiketi taşımayan testler zorunlu adımda
yeşildir. `@hata` etiketli testler ayrı adımda kırmızı olarak çalışmakta ve özet sayfasına yazılmaktadır.

Pipeline her push'ta çalışmıştır ve [Actions sayfasındaki](https://github.com/oguzhan-ozbay/bil002-bankaccount-24010903060/actions)
tüm çalışmalar yeşildir. Aşağıdaki görüntü örnek bir çalışmaya aittir
([BIL002 CI Pipeline #4](https://github.com/oguzhan-ozbay/bil002-bankaccount-24010903060/actions/runs/50300895505),
`e5b883a`, **Success**). `@hata` adımı kırmızı testler nedeniyle 1 koduyla bitmiş, `continue-on-error` sayesinde
pipeline'ı kırmızıya çevirmemiştir. Sayfadaki "Process completed with exit code 1" uyarısı bu adıma aittir.

![GitHub Actions çalışması](img/ci-pipeline.png)

Çalışmanın Summary sayfasındaki `@hata` özeti: 54 testin 54'ü kırmızıdır, hatayı artık yakalamayan test yoktur.

![@hata özeti](img/ci-hata-ozeti.png)

Çalışma günlüğündeki ilgili satırlar da aynı sayıları göstermektedir:

```text
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 175, Failures: 0, Errors: 0, Skipped: 0
[ERROR] Tests run: 54, Failures: 54, Errors: 0, Skipped: 0
@hata testleri: toplam=54, kirmizi=54
```

| Adım | Sonuç |
|------|-------|
| Checkstyle kontrolü | ✔ 0 ihlal |
| Testleri çalıştır (`-DexcludedGroups=hata`) | ✔ 175 test, 0 başarısız |
| Bulunan hata testleri (`@hata`) — toplam / kırmızı | 54 / 54 (39 JUnit + 15 Cucumber koşusu) |

---

## 9. Bulunan Hatalar

Bu bölümde her hata için ihlal edilen gereksinim, yeniden üretme adımları, beklenen ve gerçekleşen davranış ile
hatayı yakalayan testler verilmektedir. Önce özet tablo, ardından her hatanın ayrıntısı yer almaktadır.

| Hata No | Açıklama | Hangi Teknikle Bulundu | Etki Seviyesi |
|---------|----------|------------------------|---------------|
| H-01 | Negatif başlangıç bakiyesiyle hesap açılabiliyor | EP, BVA, API, BDD | Yüksek |
| H-02 | 0 TL yatırma kabul ediliyor | EP, BVA, beyaz kutu, API | Orta |
| H-03 | FROZEN / CLOSED hesaptan para çekilebiliyor | EP, beyaz kutu, API, BDD, statik analiz | Yüksek |
| H-04 | Bakiyenin tamamı çekilemiyor | BVA, beyaz kutu, BDD | Orta |
| H-05 | PREMIUM hesapta günlük toplam tam 20.000 TL çekilemiyor | BVA, beyaz kutu, BDD | Orta |
| H-06 | Günlük çekim limiti önceki günlerin çekimlerini de sayıyor | Beyaz kutu | Orta |
| H-07 | FROZEN / CLOSED hedef hesaba transfer yapılabiliyor | Karar tablosu, beyaz kutu, API, BDD, statik analiz | Yüksek |
| H-08 | Bir hesap kendisine transfer yapabiliyor | Karar tablosu, beyaz kutu, API, BDD | Yüksek |
| H-09 | Zaten FROZEN olan hesap tekrar dondurulabiliyor | Durum geçişi, beyaz kutu, API, BDD | Orta |
| H-10 | Bakiyesi sıfır olmayan hesap kapatılabiliyor | Durum geçişi, beyaz kutu, API, BDD, statik analiz | Kritik |
| H-11 | Aylık faiz kuruşları kaybediyor | EP, beyaz kutu, API, BDD, statik analiz | Kritik |
| H-12 | Reddedilen yatırma/çekim denemeleri FAILED olarak kaydedilmiyor | Beyaz kutu, BDD | Düşük |
| H-13 | Olmayan hesap sorgusu 404 yerine 200 dönüyor | API, statik analiz | Orta |
| H-14 | Hesap numarası benzersizliği garanti edilmiyor | Beyaz kutu (hata enjeksiyonu), statik analiz | Yüksek |
| H-15 | Eşzamanlı isteklerde bakiye güncellemesi kayboluyor | Beyaz kutu (eşzamanlılık), performans (canlı), statik analiz | Kritik |

### 9.1 Hata ayrıntıları

Her hata kaydı rehberdeki alanlara göre düzenlenmiştir.

**H-01 — Negatif başlangıç bakiyesi kabul ediliyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-1.4, §7 (400) |
| Yeniden üretme | `POST /api/accounts` `{"ownerName":"Ali","accountType":"STANDARD","initialBalance":-500}` |
| Beklenen / Gerçekleşen | 400 Bad Request, hesap açılmaz / 201 Created, bakiyesi -500 TL olan ACTIVE hesap |
| Yakalayan test | `AccountServiceBlackBoxTest.createAccount_negatifBaslangicBakiyesi_reddedilmeli` (EP-10), `createAccount_eksiBirKurus_reddedilmeli` (BVA-15), `AccountControllerIntegrationTest.createAccount_negatifBakiye_400Donmeli` (API-05), `hesap_acma.feature` → "Geçersiz bilgilerle hesap açılamaz" (@hata örnekleri) |
| Teknik / Etki | EP, BVA, API, BDD / Yüksek |

**H-02 — 0 TL yatırma kabul ediliyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-2.2 (`amount <= 0` reddedilir), §7 (400) |
| Yeniden üretme | ACTIVE hesap aç, `POST /{no}/deposit` `{"amount":0}` |
| Beklenen / Gerçekleşen | 400 ve FAILED kaydı / 200, DEPOSIT SUCCESS kaydı (tutar 0). Koşul `amount < 0` olarak yazılmıştır |
| Yakalayan test | `deposit_sifirMiktar_reddedilmeli` (EP-02), `deposit_sifirTL_sinirDegeri` (BVA-01), `AccountServiceWhiteBoxTest.deposit_sifir_kosulHatasi` (WB-15), `deposit_sifir_400Donmeli` (API-14) |
| Teknik / Etki | EP, BVA, beyaz kutu, API / Orta |

**H-03 — FROZEN / CLOSED hesaptan para çekilebiliyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-3.3, §4.3, §7 (409) |
| Yeniden üretme | 500 TL ile hesap aç, `POST /{no}/freeze`, `POST /{no}/withdraw` `{"amount":100}` |
| Beklenen / Gerçekleşen | 409, bakiye 500 / 200, bakiye 400. CLOSED hesapta 409 yerine 422 (yetersiz bakiye) dönmektedir. H-10 ile birleşince bakiyeli kapalı hesaptan para çekilebilmektedir |
| Yakalayan test | `withdraw_dondurulmusHesap_reddedilmeli` (EP-12), `withdraw_kapaliHesap_durumHatasiVermeli` (EP-13), `withdraw_durumKontroluYok` (WB-25), `withdraw_dondurulmus_409Donmeli` (API-19), `para_cekme.feature` → "Dondurulmuş hesaptan para çekilemez" |
| Teknik / Etki | EP, beyaz kutu, API, BDD, statik analiz / Yüksek |

**H-04 — Bakiyenin tamamı çekilemiyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-3.4 (`amount <= bakiye`, çekim sonrası bakiye 0 olabilir) |
| Yeniden üretme | 500 TL ile hesap aç, `POST /{no}/withdraw` `{"amount":500}` |
| Beklenen / Gerçekleşen | 200, bakiye 0 / 422 "Yetersiz bakiye". `ensureSufficientBalance` koşulu `amount >= balance` olarak yazılmıştır |
| Yakalayan test | `withdraw_tamBakiye_cekilebilmeli` (BVA-07), `withdraw_tamBakiye_esitlikDali` (WB-24), `para_cekme.feature` → "Bakiyenin tamamı çekilebilir" |
| Teknik / Etki | BVA, beyaz kutu, BDD / Orta |

**H-05 — PREMIUM günlük limitte tam sınır reddediliyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | Bölüm 3 (limitler kapsayıcıdır, `toplam + yeni <= limit`), R-3.5 |
| Yeniden üretme | PREMIUM, 30.000 TL hesap aç, aynı gün 15.000 TL çek, ardından 5.000 TL çek |
| Beklenen / Gerçekleşen | İkinci çekim kabul edilir / 422 "Günlük çekim limiti aşıldı". PREMIUM dalında `>=`, STANDARD dalında `>` kullanılmıştır |
| Yakalayan test | `withdraw_premiumGunlukLimit_tamSinir` (BVA-12), `withdraw_premiumEsitlikDali` (WB-23), `para_cekme.feature` → günlük limit taslağı (@hata örneği) |
| Teknik / Etki | BVA, beyaz kutu, BDD / Orta |

**H-06 — Günlük limit önceki günlerin çekimlerini de sayıyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | Bölüm 3 (yalnızca o gün yapılmış SUCCESS çekimler toplanır, her gün limit sıfırlanır), G-6 |
| Yeniden üretme | STANDARD, 10.000 TL hesap. Dün 4.500 TL çekilmiş olsun (test verisi olarak dünkü tarihle kayıt). Bugün 1.000 TL çek |
| Beklenen / Gerçekleşen | Bugünkü toplam 1.000 TL olduğu için kabul / 422. `getDailyWithdrawalTotal` tarih filtresi uygulamadan tüm zamanların çekimlerini toplamaktadır |
| Yakalayan test | `AccountServiceWhiteBoxTest.withdraw_dunkuCekimler_limiteDahilEdilmemeli` (WB-26) |
| Teknik / Etki | Beyaz kutu (zamanın test verisiyle kontrolü) / Orta |

**H-07 — FROZEN / CLOSED hedef hesaba transfer yapılabiliyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-4.3, §4.3 (transfer alma yalnızca ACTIVE), §7 (409) |
| Yeniden üretme | Kaynak (1.000 TL) ve hedef (0 TL) hesap aç, hedefi dondur, `POST /api/transactions/transfer` 100 TL |
| Beklenen / Gerçekleşen | 409, iki bakiye değişmez / 200, para dondurulmuş (ya da kapalı) hesaba geçer. `validateTransferParties` `target` parametresini kullanmamaktadır |
| Yakalayan test | `transfer_hedefDondurulmus_reddedilmeli` (DT-04), `transfer_hedefKapali_reddedilmeli` (DT-05), `transfer_hedefDurumuKontrolEdilmiyor` (WB-33), `transfer_hedefDondurulmus_409Donmeli` (API-44), `transfer.feature` → hedef durumu (@hata örnekleri) |
| Teknik / Etki | Karar tablosu, beyaz kutu, API, BDD, statik analiz / Yüksek |

**H-08 — Bir hesap kendisine transfer yapabiliyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-4.4, §7 (aynı hesaba transfer → 400) |
| Yeniden üretme | Hesap aç, `fromAccount` ve `toAccount` aynı numara olacak şekilde 100 TL transfer |
| Beklenen / Gerçekleşen | 400 / 200 "Transfer başarılı", bakiye değişmez ama iki TRANSFER SUCCESS kaydı oluşur |
| Yakalayan test | `transfer_ayniHesap_reddedilmeli` (DT-06), `transfer_ayniHesapKontroluYok` (WB-34), `transfer_ayniHesap_400Donmeli` (API-43), `transfer.feature` → "Bir hesap kendisine transfer yapamaz" |
| Teknik / Etki | Karar tablosu, beyaz kutu, API, BDD / Yüksek |

**H-09 — Zaten FROZEN olan hesap tekrar dondurulabiliyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-5.1, §4.2 (FROZEN + freeze → reddedilir), API.md (409) |
| Yeniden üretme | Hesap aç, `POST /{no}/freeze` iki kez |
| Beklenen / Gerçekleşen | İkinci istekte 409 / 200. `freezeAccount` yalnızca CLOSED durumunu kontrol etmektedir |
| Yakalayan test | `hesap_dondurulmusTekrarDondurulamaz` (ST-05), `freeze_zatenDondurulmus` (WB-37), `freeze_zatenDondurulmus_409Donmeli` (API-22), `hesap_durumu.feature` (@hata örneği) |
| Teknik / Etki | Durum geçişi, beyaz kutu, API, BDD / Orta |

**H-10 — Bakiyesi olan hesap kapatılabiliyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-7.2 (bakiye tam 0 olmalı), §4.2, §7 (409) |
| Yeniden üretme | 750 TL ile hesap aç, `POST /{no}/close` |
| Beklenen / Gerçekleşen | 409, hesap ACTIVE kalır / 200, hesap CLOSED olur ve 750 TL kapalı hesapta kalır. Kapalı hesaba yatırma, faiz ve unfreeze reddedildiği için müşterinin parası erişilemez hale gelmektedir |
| Yakalayan test | `hesap_bakiyeliAktifHesapKapatilamaz` (ST-04), `hesap_bakiyeliDondurulmusHesapKapatilamaz` (ST-08), `close_bakiyeKontroluYok` (WB-42), `close_bakiyeli_409Donmeli` (API-29), `hesap_durumu.feature` (@hata örnekleri) |
| Teknik / Etki | Durum geçişi, beyaz kutu, API, BDD, statik analiz / Kritik |

**H-11 — Aylık faiz kuruşları kaybediyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-8.3 (kuruşa yuvarlama, 2 ondalık, yarım yukarı) ve örnek tablo |
| Yeniden üretme | PREMIUM 1.000 TL hesap aç, `POST /{no}/interest` |
| Beklenen / Gerçekleşen | 1.004,17 / 1.004,00. STANDARD 1.000 → 1.002,50 yerine 1.002,00, PREMIUM 2.500,50 → 2.510,92 yerine 2.510,50. Bakiye `longValue()` ile kesilmekte ve `int` bölmesi yapılmaktadır |
| Yakalayan test | `interest_standart1000_kurusHassasiyeti` (EP-17), `interest_premium1000_kurusHassasiyeti` (EP-18), `calculateInterest_kurusKaybi` (WB-46), `interest_kurusHassasiyeti` (API-34), `faiz.feature` (@hata örnekleri) |
| Teknik / Etki | EP, beyaz kutu, API, BDD, statik analiz / Kritik |

**H-12 — Reddedilen denemeler FAILED olarak kaydedilmiyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-2.7, R-3.8, Bölüm 6 |
| Yeniden üretme | 100 TL ile hesap aç, 20.000 TL yatırmayı (limit aşımı) ya da 500 TL çekimi (yetersiz bakiye) dene, `GET /{no}/transactions` |
| Beklenen / Gerçekleşen | DEPOSIT/WITHDRAWAL tipinde, FAILED durumunda, `balanceAfter` = 100 olan bir kayıt / Geçmiş boş. `TransactionService.record` her zaman SUCCESS yazmakta ve reddedilen akışlarda hiç çağrılmamaktadır |
| Yakalayan test | `reddedilenYatirma_failedKaydiOlusmali` (WB-47), `reddedilenCekim_failedKaydiOlusmali` (WB-48), `para_cekme.feature` → "Reddedilen çekim denemesi kayıt altına alınır" |
| Teknik / Etki | Beyaz kutu, BDD / Düşük |

**H-13 — Olmayan hesap sorgusu 200 dönüyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-10.2 |
| Yeniden üretme | `GET /api/accounts/1000000004` (var olmayan numara) |
| Beklenen / Gerçekleşen | 404 ve §7 formatında hata gövdesi / 200 OK, boş gövde |
| Yakalayan test | `AccountControllerIntegrationTest.getAccount_bulunamayan_404Donmeli` (API-08), Postman `[H-13]` |
| Teknik / Etki | API, statik analiz / Orta |

**H-14 — Hesap numarası benzersizliği garanti edilmiyor**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-1.5 (hiçbir koşulda iki hesap aynı numarayı almamalı) |
| Yeniden üretme | Beyaz kutu, `AccountService`'in `random` alanını sabit değer döndüren bir `Random` ile değiştir ve iki hesap aç |
| Beklenen / Gerçekleşen | İkinci hesap farklı numara almalı / İki hesap da `1876543210` numarasını alır, sistem hata vermez. Kodda var mı kontrolü, sütunda `unique` kısıtı ve çakışmada yeniden deneme bulunmamaktadır. Gerçek çakışmada `findByAccountNumber` birden fazla sonuç bulacağı için o numara üzerindeki her istek 500 dönecektir |
| Yakalayan test | `AccountServiceWhiteBoxTest.createAccount_numaraCakismasi_ikinciHesapAyniNumarayiAlmamali` (WB-06) |
| Teknik / Etki | Beyaz kutu (hata enjeksiyonu), statik analiz / Yüksek |

**H-15 — Eşzamanlı isteklerde güncelleme kaybı**

| Alan | Değer |
|------|-------|
| İhlal edilen gereksinim | R-2.5 (yeni bakiye = eski bakiye + amount), G-5, R-1.5'teki "eşzamanlı istekler dahil" vurgusu |
| Yeniden üretme | Tek hesap aç, aynı hesaba çok sayıda paralel `deposit` gönder (JMeter S1 ya da `EsZamanliIslemTest`), sonra bakiye ile başarılı DEPOSIT kayıtlarının toplamını karşılaştır |
| Beklenen / Gerçekleşen | bakiye = başlangıç + başarılı kayıt sayısı × tutar / **Yerel (`EsZamanliIslemTest`, 16 iş parçacığı, 400 × 10 TL):** 400 yatırmanın hepsi başarılı ve 400 DEPOSIT SUCCESS kaydı oluşmuş, buna rağmen bakiye 5.000 TL yerine 1.450–1.530 TL çıkmıştır (art arda 5 koşuda 1.530 / 1.510 / 1.470 / 1.450 / 1.520 TL, yani her seferinde yaklaşık 3.500 TL kayıp). Kayıtlar yazılıp bakiye kaybolduğu için müşteri geçmişte görünen parayı hesabında bulamamaktadır. **Yerel JMeter denemesi (HTTP, 20 kullanıcı, 30 sn):** 2.728 başarılı yatırmada beklenen 28.280 TL yerine 13.280 TL (15.000 TL kayıp). Eşzamanlı transferlerde A + B toplamı 20.000 TL yerine 20.023 TL çıkmıştır, yani güncelleme kaybı transferde sistemde para oluşmasına yol açmaktadır (G-5, R-4.6). Özet: `performans/sonuclar/yerel-deneme-ozet.txt`. **Canlı (JMeter, 50 kullanıcı, 60 sn):** 6.921 başarılı yatırmada beklenen 70.210 TL yerine 56.080 TL (**14.130 TL kayıp**). Transfer hesaplarında A + B = 20.059 TL (59 TL fazla) |
| Yakalayan test | `EsZamanliIslemTest.esZamanliYatirma_bakiyeTutarliKalmali` (CC-01), JMeter "R-2.5 bakiye tutarlılığı" doğrulaması |
| Teknik / Etki | Beyaz kutu, performans (canlı servis), statik analiz / Kritik |

---

## 10. Sonuç ve Değerlendirme

Kısım 1'de 15 hata bulunmuş ve her biri en az bir otomatik testle kanıtlanmıştır. Tekniklerin hangi tür hatayı
bulduğu belirgin biçimde ayrışmaktadır.

Sınır değer analizi karşılaştırma operatörü hatalarını (`<` yerine `<=`, `>` yerine `>=`) doğrudan yakalamıştır
(H-02, H-04, H-05). Bu hatalar denklik sınıfı testlerinde sınıfın ortasından değer seçildiği için görünmemektedir.
Karar tablosu transferde tek tek düşünüldüğünde kolay atlanan koşul kombinasyonlarını (hedef hesabın durumu, aynı
hesap) ortaya çıkarmıştır (H-07, H-08). Durum geçiş testi §4.2 tablosunun 11 satırının tamamı yazıldığı için
yalnızca "mutlu yol" geçişlerinde görünmeyen H-09 ve H-10'u bulmuştur.

Bazı hatalar yalnızca belirli bir teknikle bulunabilmiştir. H-06 zamanın kontrol edilmesini gerektirdiği için
yalnızca beyaz kutu bakışıyla (test verisine dünkü tarihli kayıt yazarak) gösterilebilmiştir. H-14 doğal olarak
çok düşük olasılıkla ortaya çıktığı için ancak rastgele üretecin kontrol edildiği bir hata enjeksiyonu testiyle
kanıtlanabilmiştir. H-13 servis katmanında değil controller'da olduğu için servis üzerinden çalışan kara/beyaz
kutu testleri tarafından değil, yalnızca API/entegrasyon testleri tarafından yakalanmıştır. H-15 tek istekle
hiçbir zaman görünmemekte, eşzamanlı yük altında ortaya çıkmaktadır. Canlı serviste JMeter ile ölçülen 14.130 TL
kayıp, transferlerde iki hesabın toplamının 59 TL artması ve karşılıklı transferlerdeki HTTP 500 yanıtları yalnızca
gerçek eşzamanlı yük altında görülebilmiştir. Statik kod incelemesi ise kodu hiç
çalıştırmadan altı hatanın kök nedenini (kullanılmayan `target` parametresi, tam sayı bölmesi, eksik
`requireActive` çağrısı vb.) göstermiştir.

Projeye yeniden başlanacak olsa statik analiz en başta ve araçla (SonarLint/SonarQube) yapılırdı, çünkü bulduğu
ipuçları dinamik test tasarımını hızlandırmıştır. Ayrıca zamana bağlı kurallar için `Clock` enjeksiyonu
gerektiğini erken fark etmek, test verisi yazma yerine daha temiz bir zaman kontrolü sağlardı. Son olarak
eşzamanlılık testleri canlı servisteki yük testinden önce yerelde tasarlanarak bulgunun nedenini ve kanıtını
ayırmak kolaylaşırdı.

---

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

Bu kısımda bir web arayüzü gerçek bir tarayıcı sürülerek uçtan uca test edilmektedir. Çalışma ayrı bir repoda
yer almaktadır ve Java 17, Maven, Selenium WebDriver 4, Cucumber-JVM ve JUnit 5 yığınını kullanmaktadır.
Ayrıntılı gereksinimler için ödev dokümanındaki "Kısım 2 — Selenium + Cucumber" bölümüne bakılabilir.

## K2.1 Seçilen Uygulama

Uygulama seçiminde otomasyona açık, herkese açık ve kararlı bir deneme sitesi tercih edilmiştir.

**Site / uygulama:** The Internet — https://the-internet.herokuapp.com

**Neden seçildi:** Site otomasyon pratiği için hazırlanmıştır, kararlıdır ve CAPTCHA, 2FA ya da gerçek ödeme
içermemektedir. Tek sitede hem klasik form akışı hem de zamanlamaya bağlı dinamik öğeler (gecikmeli yükleme,
AJAX ile kaldırılan ve etkinleşen kontroller) bulunduğu için açık bekleme stratejisini gerçekten sınamaktadır.
Giriş için yalnızca sitenin sayfada verdiği demo hesabı (`tomsmith`) kullanılmıştır.

**Test edilen akışlar:** giriş/çıkış (`/login`, `/secure`), dinamik içerik (`/dynamic_loading/1`,
`/dynamic_loading/2`, `/dynamic_controls`) ve form elemanları (`/dropdown`, `/checkboxes`).

## K2.2 Senaryo Tablosu

Üç feature dosyasında 9 senaryo tanımı, örneklerle birlikte 14 senaryo koşusu bulunmaktadır.

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|-----------------|---------------:|-----------------|-------------------|---------------|
| `giris.feature` | 3 (6 koşu) | 2 pozitif, 1 negatif | Evet (4 örnek) | Geçerli giriş, geçersiz kullanıcı/şifre/boş alan, çıkış |
| `dinamik_icerik.feature` | 3 (4 koşu) | 3 pozitif | Evet (2 örnek) | Gecikmeli yükleme (gizli öğe / sonradan eklenen öğe), onay kutusu kaldır-ekle, metin alanını etkinleştir |
| `form_elemanlari.feature` | 3 (4 koşu) | 3 pozitif | Evet (2 örnek) | Açılır liste varsayılanı ve seçim, onay kutusu durum değişimi |

## K2.3 Page Object Model Yapısı

Her sayfa için bir sınıf bulunmaktadır ve locator'lar yalnızca bu sınıflarda tanımlanmaktadır. Adım tanımları
(`stepdefs`) `driver.findElement(...)` çağırmamakta, yalnızca page metotlarını kullanmaktadır.

| Page Sınıfı | Sorumluluğu (hangi sayfa/eleman) |
|-------------|----------------------------------|
| `BasePage` | Ortak `WebDriverWait`, `gorunur` / `tiklanabilir` / `tikla` / `yaz` yardımcıları, sayfa açma |
| `LoginPage` | `/login` kullanıcı adı, şifre, giriş düğmesi, bildirim (`#flash`) |
| `SecureAreaPage` | `/secure` başlık, başarı bildirimi, çıkış bağlantısı |
| `DynamicLoadingPage` | `/dynamic_loading/{1,2}` Start düğmesi, yükleme çubuğu, sonuç metni |
| `DynamicControlsPage` | `/dynamic_controls` onay kutusu kaldır/ekle, metin alanı etkinleştir, durum mesajları |
| `DropdownPage` | `/dropdown` açılır liste (`Select`) |
| `CheckboxesPage` | `/checkboxes` iki onay kutusu |

## K2.4 Bekleme (Wait) Stratejisi

Örtük bekleme (`implicitlyWait`) sıfırlanmış ve tüm beklemeler açık bekleme ile yapılmıştır. `Thread.sleep`
hiçbir yerde kullanılmamaktadır. `BasePage` her etkileşimden önce öğenin görünür (`visibilityOfElementLocated`)
ya da tıklanabilir (`elementToBeClickable`) olmasını 10 saniyelik `WebDriverWait` ile beklemektedir. Girişten
sonra sayfa geçişi `urlContains("/secure")` ile beklenmektedir. Dinamik yükleme sayfalarında yaklaşık 5 saniye
süren işlem için 20 saniyelik ikinci bir bekleme kullanılmakta, önce yükleme çubuğunun kaybolması
(`invisibilityOfElementLocated`), ardından sonuç metninin görünmesi beklenmektedir. Onay kutusu tıklamasından
sonra durumun gerçekten değiştiği `elementSelectionStateToBe` ile doğrulanmaktadır.

## K2.5 Karşılaşılan Sorunlar ve Çözümler

| Sorun | Çözüm |
|-------|-------|
| Bildirim kutusu (`#flash`) metninin sonunda kapatma işareti (×) bulunması, birebir metin karşılaştırmasını bozmaktadır | Page sınıfında metin okunurken × karakteri ayıklanmakta ve `trim()` uygulanmaktadır |
| Dinamik yükleme örnek 1'de sonuç öğesi baştan DOM'da gizli olarak bulunurken örnek 2'de sonradan eklenmektedir | `presenceOf` yerine `visibilityOfElementLocated` kullanılmıştır, böylece iki durumda da aynı bekleme çalışmaktadır |
| Dinamik kontroller sayfasında iki form da `#message` kimliğini kullanmaktadır | Locator form kapsayıcısıyla sınırlandırılmıştır (`#checkbox-example #message`, `#input-example #message`) |
| Senaryoların birbirini etkilemesi riski | Her senaryo `@Before` hook'unda yeni tarayıcı açmakta, `@After`'da kapatmaktadır. Başarısız senaryoda ekran görüntüsü rapora gömülmekte ve `target/screenshots/` altına kaydedilmektedir |
| Test makinesinde Google Chrome kurulu değildi | Ek bir kuruluma gerek kalmadan Selenium Manager hem chromedriver'ı hem de "Chrome for Testing" tarayıcısını (`~/.cache/selenium`) kendiliğinden indirmiştir. Kodda sürücü yolu sabitlenmediği için aynı yapı GitHub Actions'taki Chrome ile de çalışmaktadır |

## K2.6 Çalıştırma Sonucu

Testler `mvn test` ile headless Chrome üzerinde çalıştırılmaktadır. GitHub Actions iş akışı her push'ta aynı
komutu çalıştırıp Cucumber HTML raporunu artifact olarak yüklemektedir.

`mvn test` (headless) çıktısı:

```text
[INFO] Running tr.edu.sakarya.bil002.e2e.runner.CucumberTestRunner
[INFO] Tests run: 14, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 59.39 s -- in tr.edu.sakarya.bil002.e2e.runner.CucumberTestRunner
[INFO] Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time:  01:00 min
```

Testler yerelde art arda iki kez çalıştırılmış ve iki koşuda da 14 senaryonun tamamı geçmiştir. Aynı testler
Kısım 2 reposunun [GitHub Actions çalışmasında](https://github.com/oguzhan-ozbay/bil002-selenium-cucumber-24010903060/actions/runs/50300309937)
headless Chrome ile de `Tests run: 14, Failures: 0` sonucuyla geçmiştir. İlk denemede Maven Central geçici olarak
"429 Too Many Requests" döndürdüğü için bağımlılıklar indirilememiş, çalışma yeniden başlatıldığında yeşil olmuştur. Cucumber HTML raporu
Kısım 2 reposunda `docs/cucumber-report.html` olarak da bulunmaktadır.

![Kısım 2 Cucumber raporu](img/kisim2-cucumber.png)
