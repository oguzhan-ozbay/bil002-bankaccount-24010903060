# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:**
**Öğrenci No:**
**Tarih:**
**Kısım 1 Repo URL (BankAccount):**
**Kısım 2 Repo URL (Selenium + Cucumber):**

> Bu rapor **tek bir PDF** olarak **BYS üzerinden** teslim edilir (son tarih: **18 Aralık 2026 Cuma**;
> dosya adı `OgrenciNo_AdSoyad_BIL002.pdf`). Yukarıdaki kapak bilgileri, özellikle **iki repo linki**,
> PDF'in ilk sayfasında bulunmalıdır. Rapor ayrıca reponuzda `docs/RAPOR.md` olarak da kalmalıdır. Aşağıdaki
> **Bölüm 1–10 Kısım 1**'i, en sondaki **Kısım 2** başlığı ise Selenium/Cucumber çalışmasını kapsar.

---

# KISIM 1 — BankAccount API Testleri

## 1. Statik Test Sonuçları
(SonarQube / Checkstyle bulguları)

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | | | | | |

---

## 2. Kara Kutu Test Vakaları

### 2.1 Denklik Sınıfı Tablosu

| Test ID | Giriş | Beklenen | Gerçekleşen | Sonuç |
|---------|-------|----------|-------------|-------|
| EP-01 | | | | ✔ / ✘ |

### 2.2 Sınır Değer Analizi Tablosu

| Test ID | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---------|----------|-------|-------------|----------|-------------|-------|
| BVA-01 | | | | | | ✔ / ✘ |

### 2.3 Karar Tablosu

| Koşul / Eylem | K1 | K2 | K3 | K4 | ... |
|---------------|----|----|----|----|-----|
| **Koşul:** | | | | | |
| **Eylem:** | | | | | |
| Test ID | | | | | |
| Sonuç | | | | | |

### 2.4 Durum Geçiş Tablosu

| Test ID | Başlangıç Durumu | Olay | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---------|------------------|------|----------------|-------------------|-------|
| ST-01 | | | | | ✔ / ✘ |

---

## 3. Beyaz Kutu Test Sonuçları
(JaCoCo ekran görüntüsü ve açıklama)

- Branch Coverage: %
- Statement Coverage: %

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|-------|-------------|-------------|--------------|
| | | | |

---

## 4. TDD Uygulaması
(Hangi özellik için, nasıl uygulandı)

- **Özellik:**
- **Kırmızı (Red):** Yazılan başarısız test ve hata çıktısı
- **Yeşil (Green):** Testi geçiren en küçük kod değişikliği
- **Yeniden düzenleme (Refactor):** Yapılan iyileştirme
- **İlgili commit'ler:**

---

## 5. BDD Senaryoları
(Feature dosyalarının listesi ve açıklamaları)

| Feature Dosyası | Senaryo Sayısı | Açıklama | Sonuç |
|-----------------|----------------|----------|-------|
| | | | |

---

## 6. Entegrasyon ve API Testleri
(Postman koleksiyonu özeti)

| Test ID | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---------|-------|----------|--------------|-----------------|-------|
| API-01 | | | | | ✔ / ✘ |

---

## 7. Performans Testi Sonuçları
(JMeter raporu özeti, grafik)

| Senaryo | Kullanıcı Sayısı | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---------|------------------|------------------------|----------|-----------------------|--------|
| | | | | | |

---

## 8. CI/CD Pipeline
(GitHub Actions ekran görüntüsü)

---

## 9. Bulunan Hatalar

| Hata No | Açıklama | Hangi Teknikle Bulundu | Etki Seviyesi |
|---------|----------|------------------------|---------------|
| | | | |

> Her hata için: ilgili gereksinim kodu (örn. R-3.4), hatayı yakalayan test metodu ve
> beklenen / gerçekleşen davranışı belirtin.

---

## 10. Sonuç ve Değerlendirme

---

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

> Ayrıntılı gereksinimler: [ODEV_KISIM2_SELENIUM_CUCUMBER.md](ODEV_KISIM2_SELENIUM_CUCUMBER.md)

### K2.1 Seçilen Uygulama
- **Site / uygulama:**
- **Neden seçildi:**
- **Test edilen akışlar (en az 2):**

### K2.2 Senaryo Tablosu

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|-----------------|:--------------:|:---------------:|:-----------------:|---------------|
| | | | | |

### K2.3 Page Object Model Yapısı

| Page Sınıfı | Sorumluluğu (hangi sayfa/eleman) |
|-------------|----------------------------------|
| | |

### K2.4 Bekleme (Wait) Stratejisi
(Nerede `WebDriverWait` / `ExpectedConditions` kullanıldı?)

### K2.5 Karşılaşılan Sorunlar ve Çözümler
(Kırılgan locator, dinamik içerik, zamanlama vb.)

### K2.6 Çalıştırma Sonucu
(`mvn test` çıktısı veya Cucumber HTML raporu ekran görüntüsü)
