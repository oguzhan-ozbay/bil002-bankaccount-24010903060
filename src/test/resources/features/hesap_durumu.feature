# Gereksinimler: Bölüm 4.2 durum geçiş tablosu, R-5.x, R-6.x, R-7.x
# Adım tanımları: HesapDurumuAdimlari, OrtakAdimlar

Feature: Hesap Durumu Yönetimi
  Banka bir hesabı dondurabilmeli, dondurmayı kaldırabilmeli ve bakiyesi sıfır olan hesabı kapatabilmelidir

  Scenario: Dondurma ve çözme bakiyeyi değiştirmez
    Given bakiyesi 400 TL olan bir STANDARD hesap vardır
    When hesap üzerinde "dondurma" işlemi yapılır
    Then hesabın durumu "dondurulmuş" olmalıdır
    And hesap bakiyesi 400 TL olmalıdır
    When hesap üzerinde "çözme" işlemi yapılır
    Then hesabın durumu "aktif" olmalıdır
    And hesap bakiyesi 400 TL olmalıdır

  Scenario Outline: Durum geçiş tablosu
    Given bakiyesi <bakiye> TL olan bir STANDARD hesap vardır
    And hesabın durumu "<baslangic>" olsun
    When hesap üzerinde "<olay>" işlemi yapılır
    Then işlemin sonucu "<sonuc>" olmalıdır
    And hesabın durumu "<yeniDurum>" olmalıdır

    Examples: Gereksinimlere uyan geçişler
      | baslangic   | bakiye | olay     | sonuc        | yeniDurum   |
      | aktif       | 0      | dondurma | kabul        | dondurulmuş |
      | aktif       | 0      | çözme    | hesap durumu | aktif       |
      | aktif       | 0      | kapatma  | kabul        | kapalı      |
      | dondurulmuş | 0      | çözme    | kabul        | aktif       |
      | dondurulmuş | 0      | kapatma  | kabul        | kapalı      |
      | kapalı      | 0      | dondurma | hesap durumu | kapalı      |
      | kapalı      | 0      | çözme    | hesap durumu | kapalı      |
      | kapalı      | 0      | kapatma  | hesap durumu | kapalı      |

    # R-5.1 (H-09) ve R-7.2 (H-10)
    @hata
    Examples: Uygulamanın gereksinimden saptığı geçişler
      | baslangic   | bakiye | olay     | sonuc        | yeniDurum   |
      | dondurulmuş | 0      | dondurma | hesap durumu | dondurulmuş |
      | aktif       | 500    | kapatma  | hesap durumu | aktif       |
      | dondurulmuş | 500    | kapatma  | hesap durumu | dondurulmuş |
