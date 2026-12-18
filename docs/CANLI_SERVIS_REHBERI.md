# Canlı Servis Rehberi — Sunucudaki BankAccount API'yi Test Etme

Bu dönem testlerinin bir kısmını, **sunucuda canlı çalışan** bir `bankaccount-api` örneğine karşı
yapacaksınız. Kendi makinenizde çalıştırdığınız kopya geliştirme/birim test içindir; **API kabul
testi ve performans/eşzamanlılık testleri** ise bu canlı servise karşı yapılır — çünkü bazı hatalar
yalnızca gerçek HTTP ve gerçek yük altında ortaya çıkar.

> Çalıştığınız kod ile sunucudaki kod **aynıdır**. Canlı servis bir "gizli kutu" değil; amacı gerçek
> bir dağıtım (deployment) ortamında test deneyimi kazanmanızdır.

---

## 1. Erişim

| | |
|---|---|
| **Portal** | https://lab.mykucukkara.com |
| **Giriş** | Öğrenci numaranız + size özel **token** |
| **Token sorgulama** | https://lab.mykucukkara.com/token (öğrenci numaranızla token'ınızı öğrenin) |

**Adımlar:**
1. Portalı açın, öğrenci numaranızı ve token'ınızı girin, **"Örneğimi başlat"** deyin.
   - Token'ınızı bilmiyorsanız, portaldaki **"Öğrenci numaranla token sorgula"** bağlantısından
     (ya da doğrudan `https://lab.mykucukkara.com/token`) öğrenci numaranızı girerek öğrenebilirsiniz.
2. Size özel bir adres verilir, örneğin:
   `https://lab.mykucukkara.com/s/<TOKEN>/`
3. Bu adres sizin **temel (base) URL**'nizdir. API uç noktaları bunun altındadır:
   - `https://lab.mykucukkara.com/s/<TOKEN>/api/accounts`
   - `https://lab.mykucukkara.com/s/<TOKEN>/api/accounts/{no}/deposit`

> ⚠️ `/s/<TOKEN>` kısmı adresinizin **ayrılmaz parçasıdır**; her istekte korunmalıdır.

### Önemli kurallar
- **Örnek süresi:** Her örnek ~**180 dakika** çalışır, sonra otomatik kapanır. Tekrar başlatabilirsiniz.
- **Veri sıfırlanır:** Veritabanı bellek içidir. Örnek yeniden başlayınca **tüm veriler silinir**.
  Bu yüzden her test senaryosunda **yeni bir hesap** oluşturup yalnızca onun üzerinden doğrulayın.
- **İzole:** Her öğrencinin kendi örneği vardır; kimse sizin verinizi görmez/bozamaz.
- **Kapasite:** Aynı anda sınırlı sayıda örnek çalışır. "Kapasite dolu" görürseniz birkaç dakika
  sonra tekrar deneyin.
- **Token gizli:** Token'ınızı kimseyle paylaşmayın. Paylaşımdan doğan kopya sorumluluğu size aittir.
- **Saygılı kullanım:** Performans testi dışında aşırı/otomatik yük bindirmeyin; başkalarının erişimini
  engelleyecek davranışlardan kaçının.

---

## 2. Hızlı kontrol (tarayıcı / curl)

Örneğiniz başladıktan sonra:

```bash
# Tüm hesaplar (boş liste beklenir)
curl https://lab.mykucukkara.com/s/<TOKEN>/api/accounts

# Hesap aç
curl -X POST https://lab.mykucukkara.com/s/<TOKEN>/api/accounts \
  -H "Content-Type: application/json" \
  -d '{"ownerName":"Ali Veli","accountType":"STANDARD","initialBalance":100}'
```

---

## 3. Postman'i canlı servise yöneltme

1. Postman'de bir **Environment** oluşturun (ör. `BIL002-Canli`).
2. Bir değişken ekleyin:
   - **Variable:** `baseUrl`
   - **Value:** `https://lab.mykucukkara.com/s/<TOKEN>`
3. İsteklerinizde adres yerine `{{baseUrl}}/api/accounts` yazın.
4. Hesap numarasını istekler arasında taşımak için, hesap açan isteğin **Tests** sekmesinde:
   ```javascript
   const r = pm.response.json();
   pm.environment.set("hesapNo", r.accountNumber);
   pm.test("201 veya 200 döndü", () => pm.expect(pm.response.code).to.be.oneOf([200,201]));
   ```
   Sonraki isteklerde `{{baseUrl}}/api/accounts/{{hesapNo}}/deposit` kullanın.
5. Koleksiyonu dışa aktarıp `docs/postman/bankaccount.postman_collection.json` olarak repoya ekleyin.

> Yerel (localhost:8080) ve canlı ortam için iki ayrı Environment tutabilirsiniz; aynı koleksiyon
> ikisinde de çalışır.

---

## 4. JMeter'i canlı servise yöneltme (performans testi)

**HTTP Request Defaults** öğesinde:
- **Protocol:** `https`
- **Server Name or IP:** `lab.mykucukkara.com`
- **Port Number:** `443`
- **Path (ön ek):** `/s/<TOKEN>`  → her örnekleyicide path'i `/s/<TOKEN>/api/...` yazın

**Önerilen yük senaryoları:**
- **Eşzamanlı para yatırma + bakiye tutarlılığı:** Tek bir hesap açın. 50 eşzamanlı kullanıcı,
  60 saniye boyunca **aynı hesaba** sabit tutarlı `deposit` yapsın. Test bitince hesabın bakiyesini
  sorgulayın ve **beklenen toplamla** (işlem sayısı × tutar + başlangıç) karşılaştırın. Tutuyor mu?
- **Eşzamanlı transfer:** İki hesap arasında eşzamanlı transferler yapıp, iki hesabın bakiye
  toplamının sabit kaldığını doğrulayın.

Sonuçları (`.csv` / HTML rapor) `performans/sonuclar/` altına, test planını
`performans/bankaccount-yuk-testi.jmx` olarak ekleyin. Raporda ortalama/90. persentil yanıt süresi,
saniyedeki istek sayısı, hata yüzdesi ve **tutarlılık bulgularınızı** yorumlayın.

> İpucu: Bazı hatalar tek istekte görünmez; yalnızca **eşzamanlılık** altında ortaya çıkar.
> Bakiye beklediğinizden farklı çıkıyorsa bu bir bulgudur — raporlayın.

---

## 5. Bu ortamda ne test edilir?

| Teknik | Yerel mi, canlı mı? |
|--------|---------------------|
| Statik analiz, birim test, beyaz kutu, kapsama, TDD, BDD | **Yerel** (kendi makineniz) |
| Kara kutu senaryolarının bir kısmı (API üzerinden) | İkisi de olur |
| **API / entegrasyon kabul testi** | **Canlı servis** |
| **Performans & eşzamanlılık** | **Canlı servis** |

**Canlı Servis Kabul & Keşif Testi (rapor bölümü):** Yalnızca canlı servise API üzerinden erişerek,
`GEREKSINIMLER.md`'deki kurallara uyup uymadığını sistematik biçimde deneyin. Uygulamanın belgeden
saptığı her davranışı — hangi `R-x.y` kuralını ihlal ettiği, yeniden üretme adımları ve
beklenen/gerçekleşen sonuç ile — kanıtlı bir hata kaydı olarak raporlayın.

---

## 6. Sorun giderme

| Belirti | Çözüm |
|---------|-------|
| Portal açılmıyor | İnternet bağlantınızı kontrol edin; adres `https://lab.mykucukkara.com` |
| "Öğrenci no veya token hatalı" | Numara/token'ı birebir girin (baş/son boşluk olmasın) |
| "Kapasite dolu" | Birkaç dakika sonra tekrar deneyin |
| `/s/<TOKEN>/api/...` 502/504 | Örnek yeni başlıyor olabilir; 10-20 sn bekleyip tekrar deneyin |
| Verilerim kaybolmuş | Normal — örnek yeniden başladıysa bellek içi DB sıfırlanır; yeni hesap açın |
| Yük testinde çok hata | Sunucu o an yoğun olabilir; sanal kullanıcı sayısını düşürün ve birkaç dakika sonra tekrar deneyin |
| İstekler **403 Forbidden** dönüyor (özellikle otomatik araçlarda) | JMeter/komut-satırı araçlarında normal bir **User-Agent** başlığı ayarlayın (JMeter: *HTTP Header Manager* → `User-Agent: Mozilla/5.0`). Tarayıcıdan sorun yoksa bu, güvenlik filtresinin bot imzasını engellemesidir. |
