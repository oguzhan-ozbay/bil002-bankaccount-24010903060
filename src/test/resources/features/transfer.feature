# Gereksinimler: R-4.1 – R-4.8, G-5
# Adım tanımları: TransferAdimlari, OrtakAdimlar

Feature: Hesaplar Arası Transfer
  Müşteri bir hesabından başka bir aktif hesaba para gönderebilmelidir

  Scenario: İki aktif hesap arasında transfer
    Given "Ayşe" adına bakiyesi 1000 TL olan aktif bir hesap vardır
    And "Mehmet" adına bakiyesi 200 TL olan aktif bir hesap vardır
    When "Ayşe" hesabından "Mehmet" hesabına 250 TL transfer edilir
    Then işlem başarılı olmalıdır
    And "Ayşe" hesabının bakiyesi 750 TL olmalıdır
    And "Mehmet" hesabının bakiyesi 450 TL olmalıdır

  Scenario: Bakiyenin tamamı transfer edilebilir
    Given "Ayşe" adına bakiyesi 300 TL olan aktif bir hesap vardır
    And "Mehmet" adına bakiyesi 0 TL olan aktif bir hesap vardır
    When "Ayşe" hesabından "Mehmet" hesabına 300 TL transfer edilir
    Then işlem başarılı olmalıdır
    And "Ayşe" hesabının bakiyesi 0 TL olmalıdır

  Scenario: Yetersiz bakiyede transfer hiçbir hesabı değiştirmez
    Given "Ayşe" adına bakiyesi 100 TL olan aktif bir hesap vardır
    And "Mehmet" adına bakiyesi 50 TL olan aktif bir hesap vardır
    When "Ayşe" hesabından "Mehmet" hesabına 150 TL transfer edilir
    Then işlem "yetersiz bakiye" gerekçesiyle reddedilmelidir
    And "Ayşe" hesabının bakiyesi 100 TL olmalıdır
    And "Mehmet" hesabının bakiyesi 50 TL olmalıdır

  Scenario: Var olmayan hesaba transfer yapılamaz
    Given "Ayşe" adına bakiyesi 100 TL olan aktif bir hesap vardır
    When "Ayşe" hesabından var olmayan bir hesaba 10 TL transfer edilir
    Then işlem "hesap bulunamadı" gerekçesiyle reddedilmelidir
    And "Ayşe" hesabının bakiyesi 100 TL olmalıdır

  @hata
  Scenario: Bir hesap kendisine transfer yapamaz
    # R-4.4 — Rapor: H-08
    Given "Ayşe" adına bakiyesi 1000 TL olan aktif bir hesap vardır
    When "Ayşe" hesabından "Ayşe" hesabına 100 TL transfer edilir
    Then işlem "geçersiz girdi" gerekçesiyle reddedilmelidir

  Scenario Outline: Transfer yalnızca iki hesap da aktifken yapılır
    Given "Kaynak" adına bakiyesi 500 TL olan aktif bir hesap vardır
    And "Hedef" adına bakiyesi 0 TL olan aktif bir hesap vardır
    And "Kaynak" hesabının durumu "<kaynakDurumu>" olsun
    And "Hedef" hesabının durumu "<hedefDurumu>" olsun
    When "Kaynak" hesabından "Hedef" hesabına 100 TL transfer edilir
    Then işlemin sonucu "<sonuc>" olmalıdır

    Examples: Kaynak hesabın durumu
      | kaynakDurumu | hedefDurumu | sonuc        |
      | aktif        | aktif       | kabul        |
      | dondurulmuş  | aktif       | hesap durumu |

    # R-4.3: hedef hesap da ACTIVE olmalıdır — Rapor: H-07
    @hata
    Examples: Hedef hesabın durumu
      | kaynakDurumu | hedefDurumu | sonuc        |
      | aktif        | dondurulmuş | hesap durumu |
      | aktif        | kapalı      | hesap durumu |
