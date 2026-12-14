# Gereksinimler: R-3.1 – R-3.8, Bölüm 3 (günlük çekim limiti), Bölüm 6
# Adım tanımları: ParaCekmeAdimlari, OrtakAdimlar

Feature: Para Çekme
  Müşteri hesabındaki parayı, bakiyesi ve günlük limiti el verdiği ölçüde çekebilmelidir

  Scenario: Bakiyenin bir kısmı çekilir
    Given bakiyesi 1000 TL olan bir STANDARD hesap vardır
    When hesaptan 300 TL çekilir
    Then işlem başarılı olmalıdır
    And hesap bakiyesi 700 TL olmalıdır
    And işlem geçmişinde WITHDRAWAL türünde SUCCESS durumunda bir kayıt bulunmalıdır

  @hata
  Scenario: Bakiyenin tamamı çekilebilir
    # R-3.4 — Rapor: H-04
    Given bakiyesi 500 TL olan bir STANDARD hesap vardır
    When hesaptan 500 TL çekilir
    Then işlem başarılı olmalıdır
    And hesap bakiyesi 0 TL olmalıdır

  Scenario: Bakiyeden fazla para çekilemez
    Given bakiyesi 500 TL olan bir STANDARD hesap vardır
    When hesaptan 500.01 TL çekilir
    Then işlem "yetersiz bakiye" gerekçesiyle reddedilmelidir
    And hesap bakiyesi değişmemelidir

  Scenario: Sıfır tutarlı çekim reddedilir
    Given bakiyesi 500 TL olan bir STANDARD hesap vardır
    When hesaptan 0 TL çekilir
    Then işlem "geçersiz tutar" gerekçesiyle reddedilmelidir

  @hata
  Scenario: Dondurulmuş hesaptan para çekilemez
    # R-3.3 — Rapor: H-03
    Given bakiyesi 500 TL olan bir STANDARD hesap vardır
    And hesabın durumu "dondurulmuş" olsun
    When hesaptan 100 TL çekilir
    Then işlem "hesap durumu" gerekçesiyle reddedilmelidir
    And hesap bakiyesi değişmemelidir

  @hata
  Scenario: Reddedilen çekim denemesi kayıt altına alınır
    # R-3.8, Bölüm 6 — Rapor: H-12
    Given bakiyesi 100 TL olan bir STANDARD hesap vardır
    When hesaptan 250 TL çekilir
    Then işlem "yetersiz bakiye" gerekçesiyle reddedilmelidir
    And işlem geçmişinde WITHDRAWAL türünde FAILED durumunda bir kayıt bulunmalıdır

  Scenario Outline: Günlük çekim limiti hesap türüne göre uygulanır
    Given bakiyesi <bakiye> TL olan bir <tur> hesap vardır
    And bugün hesaptan daha önce <onceki> TL çekilmiştir
    When hesaptan <tutar> TL çekilir
    Then işlemin sonucu "<sonuc>" olmalıdır

    Examples: Limit içinde veya limiti aşan çekimler
      | tur      | bakiye | onceki | tutar   | sonuc       |
      | STANDARD | 8000   | 3000   | 2000    | kabul       |
      | STANDARD | 8000   | 5000   | 0.01    | limit aşımı |
      | STANDARD | 8000   | 1000   | 4500    | limit aşımı |
      | PREMIUM  | 30000  | 5000   | 5000.01 | kabul       |
      | PREMIUM  | 30000  | 19000  | 1000.01 | limit aşımı |

    # Bölüm 3: limitler kapsayıcıdır — Rapor: H-05
    @hata
    Examples: PREMIUM için tam limit sınırı
      | tur     | bakiye | onceki | tutar | sonuc |
      | PREMIUM | 30000  | 15000  | 5000  | kabul |
