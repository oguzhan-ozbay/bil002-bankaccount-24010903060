# Gereksinimler: R-1.1 – R-1.7
# Adım tanımları: HesapAcmaAdimlari, OrtakAdimlar

Feature: Hesap Açma
  Yeni müşteri geçerli bilgilerle STANDARD veya PREMIUM hesap açabilmelidir

  Scenario: Geçerli bilgilerle hesap açılır
    When "Ayşe Yılmaz" adına "PREMIUM" türünde "2500" TL başlangıç bakiyesiyle hesap açılır
    Then işlem başarılı olmalıdır
    And hesabın durumu "aktif" olmalıdır
    And hesap bakiyesi 2500 TL olmalıdır
    And hesap numarası ilk hanesi 0 olmayan 10 haneli bir sayı olmalıdır
    And hesabın işlem geçmişi boş olmalıdır

  Scenario: Başlangıç bakiyesi verilmezse hesap sıfır bakiyeyle açılır
    When "Ali Veli" adına "STANDARD" türünde başlangıç bakiyesi belirtilmeden hesap açılır
    Then işlem başarılı olmalıdır
    And hesap bakiyesi 0 TL olmalıdır

  Scenario Outline: Geçersiz bilgilerle hesap açılamaz
    When "<ad>" adına "<tur>" türünde "<bakiye>" TL başlangıç bakiyesiyle hesap açılır
    Then işlemin sonucu "<sonuc>" olmalıdır

    Examples: Ad ve hesap türü kuralları
      | ad   | tur      | bakiye | sonuc          |
      |      | STANDARD | 100    | geçersiz girdi |
      |      | PREMIUM  | 100    | geçersiz girdi |
      | Ali  | standard | 100    | geçersiz girdi |
      | Ali  | GOLD     | 100    | geçersiz girdi |
      | Ali  | STANDARD | 0      | kabul          |

    # R-1.4: negatif başlangıç bakiyesi reddedilir — Rapor: H-01
    @hata
    Examples: Negatif başlangıç bakiyesi
      | ad  | tur      | bakiye | sonuc          |
      | Ali | STANDARD | -0.01  | geçersiz girdi |
      | Ali | PREMIUM  | -500   | geçersiz girdi |
