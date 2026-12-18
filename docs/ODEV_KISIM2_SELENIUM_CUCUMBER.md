# BIL 002 Dönem Projesi — Kısım 2: Selenium + Cucumber ile Web Otomasyonu

Bu belge ödevin **Kısım 2**'sini anlatır. Kısım 1 (BankAccount API testleri) için
[ODEV_REHBERI.md](ODEV_REHBERI.md) belgesine bakın.

> **Son teslim tarihi: 18 Aralık 2026 Cuma** — Rapor **BYS üzerinden, tek PDF** olarak teslim
> edilir (Kısım 1 ile aynı PDF; kapakta iki repo linki de bulunmalı).
> **Sunumlar:** Teslimi takip eden hafta, **randevulu** olarak yapılacaktır; randevu takvimi duyurulacaktır.
> **Ağırlık:** Kısım 2, ödev notunun **%25**'idir (Kısım 1 = %75).

---

## 1. Amaç

Kısım 1'de bir **API**'yi (arka uç) test ettiniz. Kısım 2'de ise bir **web arayüzünü** (ön uç),
gerçek bir tarayıcıyı sürerek **uçtan uca (E2E)** test etmenizi istiyorum. Bunu yaparken:

- **Selenium WebDriver** ile tarayıcıyı programatik olarak kontrol edeceksiniz,
- Test senaryolarını **Cucumber / Gherkin** (BDD — Davranış Odaklı Geliştirme) iş diliyle yazacaksınız,
- Sürdürülebilir bir yapı için **Page Object Model (POM)** tasarım desenini kullanacaksınız.

Böylece aynı BDD fikrini (Kısım 1'deki Cucumber senaryoları) bu kez **UI otomasyonunda** uygulamış olursunuz.

---

## 2. Hangi web uygulamasını test edeceğim?

**Test edeceğiniz web uygulamasını kendiniz seçeceksiniz.** İki yol var:

1. **Hazır, otomasyona açık bir deneme sitesi seçmek** (önerilen — en pratik), ya da
2. **Kendi geliştirdiğiniz** küçük bir web uygulamasını test etmek (örn. başka bir dersten projeniz).

### Önerilen deneme siteleri (otomasyon için tasarlanmış, ücretsiz)

| Site | Neden uygun |
|------|-------------|
| `https://www.saucedemo.com` | Giriş + ürün listeleme + sepete ekleme + ödeme akışı; klasik E2E senaryo |
| `https://the-internet.herokuapp.com` | Form, açılır menü, dosya yükleme, dinamik öğeler — kontrollü birçok senaryo |
| `https://automationexercise.com` | Kayıt, giriş, arama, sepet — gerçekçi e-ticaret akışı |
| `https://demoqa.com` | Formlar, tablolar, widget'lar; eğitim amaçlı |

### Seçim kuralları (uymazsa senaryolarınız kırılır / değerlendirilemez)

- Site **herkese açık** ve **kararlı** olmalı (sürekli değişen/çöken bir site seçmeyin).
- **CAPTCHA, SMS/2FA doğrulaması veya gerçek ödeme** gerektiren akışları test etmeyin.
- Sitenin **kullanım şartları otomasyonu yasaklamıyor** olmalı; gerçek kullanıcı verisi/giriş bilgisi
  kullanmayın (yalnızca sitenin verdiği demo hesapları).
- **Saygılı otomasyon:** Siteye yük bindirmeyin (yük/performans testi Kısım 1'de, **kendi** canlı
  servisimize yapılır). Burada amaç fonksiyonel UI testidir, birkaç senaryo yeterlidir.
- Seçtiğiniz site ve test ettiğiniz akışlar **en az 2 farklı sayfa/işlev** içermeli (örn. giriş + sepet).

> Ne seçeceğinizden emin değilseniz **`saucedemo.com`** ile başlayın: giriş, ürün ekleme, sepet ve
> ödeme adımları zengin ve kararlı senaryolar üretir.

---

## 3. Kullanacağınız teknolojiler

Kısım 1 ile uyumlu olması için **Java + Maven** yığınını kullanın:

- **Java 17** (veya Kısım 1 ile aynı sürüm)
- **Maven**
- **Selenium WebDriver 4** (sürücü yönetimi için Selenium Manager kendiliğinden çalışır; isterseniz
  `WebDriverManager` kütüphanesi)
- **Cucumber-JVM** (`cucumber-java`, `cucumber-junit-platform-engine`)
- **JUnit 5** (koşucu olarak)
- Tarayıcı: **Chrome** veya **Firefox** (biri yeterli; CI için **headless** mod önerilir)

> Gerekçeli bir isteğiniz varsa (örn. Python + Selenium + behave) **önceden bana danışın**. Varsayılan
> ve beklenen yığın Java + Cucumber-JVM'dir.

---

## 4. Proje yapısı (ayrı repo)

Kısım 2 **ayrı bir GitHub reposunda** teslim edilir (Kısım 1 reposuyla karıştırmayın).

```
<repo-kisim2>/
├── pom.xml
├── README.md                         ← hangi siteyi, neden seçtiniz; nasıl çalıştırılır
└── src/test/
    ├── java/<paket>/
    │   ├── pages/                     ← Page Object sınıfları (en az 2)
    │   │   ├── LoginPage.java
    │   │   └── ...
    │   ├── stepdefs/                  ← Gherkin adım tanımları
    │   │   └── ...Steps.java
    │   └── runner/
    │       └── CucumberTestRunner.java
    └── resources/features/           ← .feature dosyaları (en az 2)
        ├── giris.feature
        └── ...
```

**Page Object Model (POM):** Her sayfa için bir sınıf; o sayfanın elemanları (locator) ve eylemleri
(metotlar) o sınıfta toplanır. Adım tanımları (stepdefs) doğrudan `driver.findElement(...)` çağırmaz,
**page nesnelerinin metotlarını** çağırır. Bu, testlerin okunabilir ve bakımı kolay olmasını sağlar.

---

## 5. En az ne yapmalısınız? (gereksinimler)

- [ ] **En az 2 `.feature` dosyası**, toplam **en az 6 senaryo**.
- [ ] En az **1 `Scenario Outline` + `Examples`** (veri güdümlü / data-driven test).
- [ ] En az **bir pozitif** (başarılı akış) ve **bir negatif** (hatalı giriş, geçersiz veri, boş alan vb.)
      senaryo.
- [ ] **Page Object Model** kullanılmış olmalı: en az **2 page sınıfı**; stepdefs içinde çıplak locator yok.
- [ ] **Açık bekleme (explicit wait — `WebDriverWait`)** kullanın; `Thread.sleep` ile sabit bekleme
      yapmayın (gerekçeli tek-tük istisna olabilir).
- [ ] Her senaryoda en az bir **doğrulama (assertion)** olmalı (ör. başlık, URL, öğe metni, öğe görünür mü).
- [ ] En az **2 farklı sayfa/işlev** test edilmeli (ör. giriş sayfası + sepet/sonuç sayfası).
- [ ] `README.md`: seçtiğiniz site, test ettiğiniz akışlar ve **çalıştırma komutu**.

### Öneri (puanı yükseltir, zorunlu değil)

- Başarısız senaryoda **ekran görüntüsü** alıp `target/` veya `docs/img/` altına kaydetmek (Cucumber `@After` kancası).
- **Headless** modun bir profil/param ile açılıp kapanabilmesi.
- **GitHub Actions** ile testlerin otomatik koşması (headless Chrome).
- Cucumber **HTML raporu** (`cucumber.html`) üretip repoya eklemek.

---

## 6. Çalıştırma

```bash
mvn test
```

- `pom.xml`'de Cucumber + JUnit 5 bağımlılıkları ve `maven-surefire-plugin` ayarlı olmalı.
- Koşucu sınıfı (`CucumberTestRunner`) `@Suite` + `@SelectClasspathResource("features")` ile feature'ları bulmalı.
- Rapor eki: `mvn test` çıktısı veya Cucumber HTML raporunun ekran görüntüsü.

---

## 7. Gherkin örneği (yapı — kendi sitenize uyarlayın)

```gherkin
# language: tr
Özellik: Giriş ekranı
  Kullanıcı geçerli bilgilerle giriş yapabilmeli, geçersiz bilgilerde hata görmeli

  Senaryo: Geçerli kullanıcı giriş yapar
    Diyelim ki giriş sayfasındayım
     Eğer "standard_user" / "secret_sauce" bilgileriyle giriş yaparsam
    O zaman ürünler sayfasını görmeliyim

  Senaryo Taslağı: Geçersiz bilgiler reddedilir
    Diyelim ki giriş sayfasındayım
    Eğer "<kullanici>" / "<sifre>" bilgileriyle giriş yaparsam
    O zaman "<mesaj>" hata mesajını görmeliyim

    Örnekler:
      | kullanici      | sifre        | mesaj                                  |
      | locked_user    | secret_sauce | Sorry, this user has been locked out.  |
      | standard_user  | yanlis       | Username and password do not match     |
      |                | secret_sauce | Username is required                   |
```

> Yukarıdaki yalnızca **yapıyı** gösterir; adımları ve beklenen metinleri **seçtiğiniz siteye göre**
> doldurun. İngilizce Gherkin (`Given/When/Then`) de kabul edilir; `# language: tr` ile Türkçe de yazabilirsiniz.

---

## 8. Kurallar

1. Testler ve rapor **size ait** olmalıdır. Başka bir öğrenciyle aynı site + aynı senaryolar kopya sayılır.
2. Yalnızca sitenin verdiği **demo hesapları** kullanın; gerçek kişisel hesap/parola kullanmayın.
3. Seçtiğiniz siteye **yük bindirmeyin**; döngüyle yüzlerce istek atmayın.
4. Düzenli, anlamlı **commit** geçmişi tutun (tek commit'te her şey gelmesin).
5. Senaryolar **iş diliyle** yazılmalı (kod ayrıntısı Gherkin'de değil, stepdefs/page sınıflarında olur).

---

## 9. Raporlama (Kısım 2 bölümü)

Kısım 2'yi **aynı raporun** bir bölümü olarak yazın (ya da raporunuzda ayrı bir başlık açın). Şunları ekleyin:

| Başlık | İçerik |
|--------|--------|
| Seçilen uygulama | Site adresi ve neden seçtiğiniz |
| Test edilen akışlar | Hangi sayfalar/işlevler (en az 2) |
| Senaryo tablosu | Feature dosyası · senaryo sayısı · pozitif/negatif · kısa açıklama |
| POM yapısı | Hangi page sınıfları, hangi sorumluluk |
| Bekleme stratejisi | `WebDriverWait` nerede/nasıl kullanıldı |
| Karşılaşılan sorunlar | Kırılgan locator, zamanlama, dinamik içerik vb. ve çözümünüz |
| Sonuç | `mvn test` çıktısı / Cucumber raporu ekran görüntüsü |

---

## 10. Değerlendirme (Kısım 2 rubriği — 100 puan, ödevin %25'i)

| # | Kriter | Puan |
|---|--------|:---:|
| 1 | **Feature & senaryo kapsamı** (≥2 feature, ≥6 senaryo; pozitif + negatif) | 25 |
| 2 | **Scenario Outline / veri güdümlü test** (Examples ile) | 15 |
| 3 | **Page Object Model** (≥2 page sınıfı, stepdefs'te çıplak locator yok) | 20 |
| 4 | **Doğru bekleme & kararlılık** (explicit wait, `Thread.sleep` yok) | 15 |
| 5 | **Anlamlı doğrulamalar** (her senaryoda en az bir assertion) | 10 |
| 6 | **Çalışabilirlik & README** (`mvn test` çalışıyor, kurulum net) | 10 |
| 7 | **Rapor bölümü** (Bölüm 9'daki başlıklar dolu) | 5 |
| | **Toplam** | **100** |

> Öneri maddeleri (ekran görüntüsü, CI, HTML rapor) eksikleri telafi eden **bonus** olarak değerlendirilebilir.

---

## 11. Sık sorulanlar

**Hangi tarayıcı?** Chrome veya Firefox; biri yeterli. CI'da headless kullanın.

**Sürücü (driver) indirmem gerekir mi?** Selenium 4 ile **Selenium Manager** sürücüyü kendiliğinden
yönetir; genelde elle indirmeye gerek yoktur. Sorun olursa `WebDriverManager` ekleyin.

**Kendi sitemi mi test etsem, hazır bir siteyi mi?** İkisi de olur. Zaman kısıtlıysa `saucedemo.com`
gibi otomasyona hazır bir site en hızlısıdır.

**`Thread.sleep` neden yasak?** Sabit bekleme testleri hem yavaşlatır hem kırılgan yapar. Öğeyi
beklemek için `WebDriverWait` + `ExpectedConditions` kullanın.

**İki kısmı tek repoda birleştirebilir miyim?** Hayır; Kısım 2 ayrı repo olsun. Her iki repo linkini de
raporun kapağına yazın.
