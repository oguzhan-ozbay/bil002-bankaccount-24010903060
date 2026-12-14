# Gereksinimler: R-8.1 – R-8.5
# Adım tanımları: FaizAdimlari, OrtakAdimlar

Feature: Aylık Faiz
  Aktif hesaplara hesap türüne göre aylık faiz uygulanmalı ve kuruşa yuvarlanmalıdır

  Scenario: Dondurulmuş hesaba faiz uygulanmaz
    Given bakiyesi 1000 TL olan bir STANDARD hesap vardır
    And hesabın durumu "dondurulmuş" olsun
    When aylık faiz uygulanır
    Then işlem "hesap durumu" gerekçesiyle reddedilmelidir
    And hesap bakiyesi değişmemelidir

  Scenario: Faiz işlemi geçmişe INTEREST olarak yazılır
    Given bakiyesi 12000 TL olan bir STANDARD hesap vardır
    When aylık faiz uygulanır
    Then işlem başarılı olmalıdır
    And işlem geçmişinde INTEREST türünde SUCCESS durumunda bir kayıt bulunmalıdır
    And işlem geçmişindeki faiz kaydının tutarı 30 TL olmalıdır

  Scenario Outline: Aylık faiz gereksinimdeki örnek tabloyla aynı sonucu verir
    Given bakiyesi <bakiye> TL olan bir <tur> hesap vardır
    When aylık faiz uygulanır
    Then işlem başarılı olmalıdır
    And hesap bakiyesi <yeniBakiye> TL olmalıdır

    Examples: Kuruş yuvarlaması gerektirmeyen tutarlar
      | tur      | bakiye | yeniBakiye |
      | STANDARD | 12000  | 12030      |
      | STANDARD | 0      | 0          |
      | PREMIUM  | 24000  | 24100      |

    # R-8.3: faiz kuruşa yuvarlanır (2 ondalık, yarım yukarı) — Rapor: H-11
    @hata
    Examples: Kuruş hassasiyeti gerektiren tutarlar
      | tur      | bakiye  | yeniBakiye |
      | STANDARD | 1000    | 1002.50    |
      | PREMIUM  | 1000    | 1004.17    |
      | PREMIUM  | 2500.50 | 2510.92    |
