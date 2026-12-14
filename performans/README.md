# Performans ve Eşzamanlılık Testi (JMeter)

Test planı `bankaccount-yuk-testi.jmx` dört iş parçacığı grubundan oluşur ve gruplar sırayla çalışır.

| Grup | İçerik |
|------|--------|
| 0 - Kurulum | Bir yatırma hesabı (STANDARD, 1.000 TL) ve iki transfer hesabı (A, B — 10.000'er TL) açar |
| S1 | `USERS` sanal kullanıcı, `DURATION` saniye boyunca aynı hesaba 10 TL yatırır ve bakiyeyi sorgular |
| S2 | `USERS` sanal kullanıcı, `DURATION` saniye boyunca A ile B arasında karşılıklı 1 TL transfer yapar |
| 9 - Tutarlılık kontrolü | Yatırma hesabında bakiye = 1.000 + başarılı DEPOSIT kayıtları toplamı mı, A + B = 20.000 mi diye bakar |

Tutarlılık kontrolü başarısız olursa sonuç dosyasında `GUNCELLEME KAYBI` / `TOPLAM BAKIYE DEGISTI` mesajı görünür
ve konsola beklenen/gerçekleşen bakiye yazılır.

## Canlı servise karşı çalıştırma

```bash
jmeter -n -t performans/bankaccount-yuk-testi.jmx -Jtoken=<TOKEN> \
       -l performans/sonuclar/sonuc.csv -e -o performans/sonuclar/html
```

## Yerelde deneme (localhost:8080)

```bash
mvn spring-boot:run   # ayrı bir terminalde
jmeter -n -t performans/bankaccount-yuk-testi.jmx -Jprotocol=http -Jhost=localhost -Jport=8080 -Jbase= \
       -Jusers=20 -Jduration=30 -l performans/sonuclar/yerel.csv
```

Diğer parametreler: `-Jusers=50` (sanal kullanıcı), `-Jduration=60` (saniye).
HTML raporu `performans/sonuclar/html/index.html` altında oluşur. Rapor Bölüm 7 için ortalama, 90p, throughput ve
hata yüzdesi "Statistics" tablosundan alınır.
