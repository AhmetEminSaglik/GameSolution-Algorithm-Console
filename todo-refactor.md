# TODO: Refactor, 2. çözümün parçalanması ve 3. çözüm

> İnceleme tarihi: 2026-12-28. Dal: `work-uniqe-areas`, commit `b7dfd9a`.
> **2026-12-29:** `[x]` işaretli maddeler `refactor-project` dalında uygulandı. Açık kalanlar: P4, P5, C10, C11, C12, C13.
> Aşağıdaki metin değişiklikten önceki hali anlatır; dosya ve satır numaraları eski koda aittir.
>
> İnceleme turunda projedeki hiçbir koda dokunulmadı. Testler ve ölçümler kodun bir kopyasında yapıldı.
> `[A1]`, `[H2]` gibi kodlar `yapilmasi-gereken-duzeltmeler.md` içindeki maddelerdir, detayları orada.

## 0. Önce bunlar (refactor'dan önce)

- [x] **T1. Testler şu an kırmızı: 21 testten 4'ü düşüyor.**
  - Düşenler: `GameRegressionTest` (2 test), `IndependentSolutionCountTest`, `SolutionSinkHookTest`. Hepsi 12.400 bekliyor, 2.816 alıyor.
  - Sebep: 2 Ekim'deki `29389ce` commit'i `RunMapType.selected` varsayılanını `UNIQUE` yaptı (`RunMapType.java:20`). `GameHarness` tarama tipini seçmiyor, bu yüzden testler sadece simetri bölgesini geziyor.
  - Çözücü bozuk değil: kopyada varsayılanı `ALL` yapınca 21 testin hepsi geçti.
  - Yapılacak: `GameHarness.runRobot` tarama tipini parametre alsın, testler `ALL` versin. 5x5 `UNIQUE` = 2.816 için de ayrı test eklensin.
  - Neden ilk iş: refactor'un güvenlik ağı bu testler. Kırmızıyken neyi bozduğumuzu göremeyiz.
- [x] **T2. CI yok.** `.github/workflows` altına `mvn -B verify` ekle. Olsaydı T1 aynı gün yakalanırdı.
- [x] **T3. Test temizliği yanlış klasöre bakıyor.** `GameHarness.java:85` dosyaları `.` içinde arıyor, `FileWriteProcess` ise `rapor/` altına yazıyor. Test her koşuda `rapor/FileScore` ve `rapor/FileTotalScoreCount` dosyalarına ekleme yapıyor. Testte dosya yazmayan bir `PrintAble` kullan.

## 1. Hatalar

- [x] **B1. Dikdörtgen tahtada `UNIQUE` sessizce yanlış sonuç veriyor.** `Move.java:87` ve `RobotGameOver.java:45` sadece `rowCount` değerine bakıyor.
  - 5x6 denemesi: ekrana 25.569 yazdı, uyarı vermedi. Doğru toplam 113.456.
  - `--save=...` verilince varsayılan `UNIQUE` olduğu için kolayca denk gelinir.
  - En basit çözüm: `rows != cols` ise `ALL` zorunlu olsun. İleride dikdörtgenin kendi simetrisi yazılabilir.
- [x] **B2. `UNIQUE` sonucu "Total Number Solved" diye basılıyor.** 5x5'te 2.816 yazıyor ama toplam 12.400. Çarpanlı toplamı da bas veya etiketi değiştir.
- [x] **B3. Kişi modunda tahta görünmüyor.** `PlayGame.printGamelastStuation` (satır 273) gövdesi yorumda. Oyuncu sadece "Please enter direction number" görüyor, README ise oyunun oynanabildiğini söylüyor. Kişi modunun çizimini robotun logundan ayır.
- [x] **B4. Kişi modu ikinci bir `Scanner(System.in)` açıyor** (`SafeScannerInput`). `ConsoleInput` tam da bunu önlemek için yazılmış. Girdi dosyadan veya pipe'tan gelince hamleler kayboluyor.
- [x] **B5. Ölümcül hata `System.exit(0)` ile çıkıyor** (`InterruptProcess`). 0 "başarılı" demektir, script'ler hatayı göremez. Exception fırlat, çıkış kodunu `Main` versin.
- [x] **B6. Ayar dosyası okuma hatası yutuluyor.** `DbConfig` ve `Algo2CheckpointConfig` içinde dört adet `catch (Exception ignored)` var. En azından uyarı logu bas.
- [x] **B7. (Olası) Kapanışta yarış durumu.** `Algo2CheckpointWriter` buffer'ını hem çözücü hem shutdown hook kullanıyor, kilit yok. Ctrl+C anında çakışabilir. Koddan okudum, üretip denemedim.

## 2. Performans

Aynı test makinesinde, veritabanı kapalı, tek thread, 6x6 `UNIQUE`. Çözüm sayısı hepsinde 1.421.678.

| Çözücü | Hamle | Süre |
|---|---:|---:|
| Mevcut 2. çözüm | 245.055.447 | 205,8 sn |
| Aynı fikir, sade kural + bitboard (Bölüm 4) | 97.928.689 | 2,0 sn |

Yaklaşık 100 kat fark var. Hamle sayısı 2,5 kat azalıyor, geri kalan kazanç nesne üretmemekten geliyor. Mevcut kod ölçülürken makinede başka ölçümler de çalışıyordu, o yüzden oranı kabaca oku.

- [x] **P1. Her turda nesne üretimi.** `getLocationInput` her çağrıda yeni `MathFunctionForSecondSolution` ve iki `LocationsList` kuruyor. İncelenen her komşu için de `Drone`, `ArrayList` ve bir `LocationsList` daha geliyor. `[H1]`, `[H2]`, `[H3]`
- [x] **P2. Her yön kontrolünde 9'lu `if` zinciri ve yeni nesne.** `SwitchDirection.choseDirection`, aynı kontrol içinde iki kez çağrılıyor (`Validation` ve `CheckSquare`). `[A1]`
- [x] **P3. Geri adımda tahta iki kez baştan sona taranıyor.** `calculateIndexOfGivenStepInGameSquareArrays` bulunca bile durmuyor, `deleteMaxStep` ayrıca tarıyor. Gidilen yol bir `int[]` yığınında tutulursa ikisi de O(1) olur. `[H6]`
- [ ] **P4. Checkpoint snapshot'ı her çözümde alınıyor** (`Algo2CheckpointWriter.java:195`), 7x7'de 100.000'de biri yazılıyor. Son durum gerektiğinde üretilebilir. Kazancı ölçmedim, öncelik düşük.
- [ ] **P5. Çözücü tek thread.** Başlangıç kareleri birbirinden bağımsız, paralelleştirmeye uygun. Önce `RunMapType.selected` gibi statik durum kalkmalı.

## 3. Temiz kod ve tasarım

- [x] **C1.** 8 yön sınıfı, `SwitchDirection` ve `LocationsList` yerine tek `enum Direction(dx, dy)`. En çok kod silen adım. `[A1]`
- [x] **C2.** `Main` 631 satır: menü, argüman okuma, checkpoint listesi, resume ve rapor bir arada. `CliOptions`, `ConsoleMenu`, `CheckpointConsole`, `SolverRunner` olarak böl.
- [x] **C3.** 14 adet `(Robot)` cast. Hafızayı çözüm sınıfının kendisi tutarsa cast'e gerek kalmaz. `[A2]`
- [x] **C4.** `RunMapType.selected` global ve değiştirilebilir. T1'in asıl kaynağı. Constructor parametresi olsun.
- [x] **C5.** Çözücü (`game.*`) `persistence` paketine bağımlı (`RunMapType`, `GridPath`). Yön tersine dönmeli.
- [x] **C6.** `isRequiredToChangeStartLocation` içindeki `getClass().equals(...)` kontrolü. Her yeni çözümde kopyalanmak zorunda, unutulursa sessizce çalışmaz.
- [x] **C7.** 3. çözüm paketi 2. çözümün kopyası ve menüden erişilemiyor. `Graph`, `Vertex`, `Edge` kullanılmıyor. `ComparisonOfSolutions` ve `CopyModel` da öyle. Yeni 3. çözüm başlarken sil.
- [x] **C8.** Yazım hataları: `Sqaure`, `Inpecting`, `Easyly`, `Calcuation`, `Thirdt`, `Excatly`, `prepareation`. `[N1]`, `[N2]`
- [x] **C9.** `DbConfig` ve `Algo2CheckpointConfig` aynı dosyayı aynı kodla iki kez okuyor. Ortak yükleyici yap.
- [ ] **C10.** Paket adları: `Main` paketi küçük harf olmalı, kök paket `com.ahmeteminsaglik...` olmalı. `[C6]`
- [ ] **C11.** Kökte 20'ye yakın `.md` var, bir kısmı eskimiş. `docs/` altına topla. `nbproject/`, `build.xml`, `manifest.mf` silinsin. `[C5]`
- [ ] **C12.** `rapor/` altında yaklaşık 66 MB yedek git'te takipli. Release dosyası veya Git LFS düşün.
- [ ] **C13.** `master`, çalışma dalının 100 commit gerisinde (bu bilgisayardaki `origin/master`'a göre de). GitHub'a giren biri eski kodu görür. Testler yeşile dönünce birleştir.

## 4. 2. çözümün parçalanması

Bugün algoritma tek sınıfta görünüyor ama aslında dört yere dağılmış: `MathFunctionForSecondSolution`, `NavigationService`, `MoveForwardSecondSolution`, `MoveBackSecondSolution`. Karmaşıklığın ana sebebi, "bitiş adayı var mı" bilgisinin (`ExitSituation` + `Navigation` yığını) ileri ve geri adımlarda elle güncellenmesi.

### Adım A: davranışı değiştirmeden böl

Sayaçlar aynı kalmalı: 5x5 `ALL` = 12.400 / 1.023.656 / 83.076 / 511.816.

| Yeni sınıf | Tek işi | Bugün nerede |
|---|---|---|
| `ForwardScanner` | Komşuları tarar, `ScanResult` döner | `calculateForwardAvailableDirections...`, `processAccordingToOneWayNumber` |
| `ScanResult` (record) | Seçilen yön, tek yollu kare sayısı, zorunlu yön, çıkmaz mı | Sınıfın değişen alanları |
| `DeadEndRule` | `E + O <= 2` kuralı, tam sayıyla | `CalculationDeadlyPoint` (`double` ile) |
| `ExitMemory` | Bitiş adayını ve yığını yönetir: `onForward`, `onBack` | `RoadMemory`, `NavigationService`, iki `Move...SecondSolution` |
| `SecondSolution` | Yukarıdakileri sırayla çağırır | `calculateFunctionResult` |

- [x] A1. `DeadEndRule` çıkar, doğruluk tablosu testi yaz (`detayli-cozum-2.md` Bölüm 7 hazır).
- [x] A2. `ForwardScanner` + `ScanResult` çıkar.
- [x] A3. `ExitMemory` çıkar, hareket sınıflarındaki kopya koşulları oraya taşı.
- [x] A4. `MathFunctionForSecondSolution` ve `NavigationService` sınıflarını sil.
- [x] Her adımdan sonra test koş. Checkpoint formatı `RoadMemory`'ye bağlı, A3'te kaydet/yükle de denenmeli.

### Adım B: hafızasız kural (3. çözümün temeli)

`E` saklanmak zorunda değil, tahtadan okunabiliyor:

```text
w(v) = v'nin boş komşu sayısı
O    = şu anki karenin komşusu olan ve w = 1 olan boş kareler
E    = şu anki karenin komşusu OLMAYAN ve w = 1 olan boş kareler

w = 0 olan boş kare varsa ve son hamle değilse -> geri dön
E + O > 2 veya E > 1                           -> geri dön
E + O = 2                                      -> sadece O karelerine git
diğer durumda                                  -> önce O kareleri, sonra diğerleri
```

Böylece `Navigation`, `RoadMemory`, `ExitSituation` ve iki özel hareket sınıfı tamamen kalkıyor. `detayli-cozum-2.md` Bölüm 9'daki iki kaçak da kendiliğinden kapanıyor.

Kopyada denedim. Hamle sayısı o dokümandaki "ikisi birlikte" değerleriyle birebir aynı: 5x5 `ALL` 497.128, 6x6 `UNIQUE` 97.928.689. Çözüm sayıları da doğru (12.400 ve 1.421.678; 5x6'da 113.456).

**Öneri:** bunu 2. çözümün üstüne yazma, 3. çözüm olarak ekle. 2. çözümün sayaçları ve eski checkpoint'ler geçerli kalır, iki çözüm birbirini doğrular.

## 5. 3. çözüm için öneri

Yarın senin anlatacağın yöntem esas. Aşağıdakiler ona eklenebilecek katmanlar.

1. **Bitboard + hafızasız kural.** 64 kare tek `long`'a sığıyor, yani 8x8'e kadar yeterli. En büyük kazanç burada.
2. **Altın kare.** Senin notlarındaki fikir doğru: bitiş belli olunca, iki bağlantısı kalan her karenin iki bağlantısı da kullanılmak zorunda. Bir kareye üçüncü zorunlu bağlantı düşerse o dal ölüdür.
3. **Bölünme kontrolü.** Boş kareler iki adaya ayrıldıysa geri dön. 2. çözümde bu yok.
4. **Aynı durumu tekrar çözmemek (memo).** Kalan boş kareler ve bulunulan kare aynıysa, kalan çözüm sayısı da aynıdır. Sonuç tabloya yazılır.
5. **Paralel çalıştırma.** Başlangıç karesi + ilk birkaç hamle bir iş parçası olur.

Denediğim kombinasyonlar (altın kare burada 2. maddedeki genel haliyle):

| Deneme | Gezilen durum | Süre |
|---|---:|---:|
| 6x6 `UNIQUE`: kural | 48,96 M | 2,0 sn |
| 6x6 `UNIQUE`: kural + bölünme | 39,33 M | 2,9 sn |
| 6x6 `UNIQUE`: kural + bölünme + altın kare | 32,37 M | 3,8 sn |
| 6x6 `UNIQUE`: kural + memo | 9,43 M | 1,3 sn |
| 7x7 (3,0): kural + memo | 472 M | 137 sn |
| 7x7 (3,0): kural + bölünme + altın kare + memo | 215 M | 93 sn |

- 7x7 (3,0) sonucu 45.107.348, senin v2 sonucunla aynı. O kare ofis bilgisayarında 4 saat 38 dakika sürmüştü. Makineler farklı, oran kabaca okunmalı.
- Altın kare ve bölünme kontrolü dal sayısını azaltıyor ama 6x6'da kontrolün maliyeti kazancından fazla. 7x7'de memo ile birlikte işe yarıyor. Her adımda değil, seçerek çalıştırmak gerekebilir.
- 8x8 (0,0), sadece kural: ilk 19 milyon çözümde saniyede yaklaşık 440 bin çözüm. Eski koşuda saniyede yaklaşık 10.600 ölçülmüştü. `tahmini-8x8-sonucu.txt` içindeki 1,8 - 7,2 trilyonluk aralığa göre bu, tek thread'de kabaca 1,5 - 6 ay demek. Hız diğer karelerde değişir, tahmin kabadır.

### Yarın karar verilecek

- [ ] **Her çözümün yolu mu lazım, sadece sayısı mı?** Memo yalnızca saymada işe yarar, yolları tek tek vermez. Sadece sayı yeterliyse 3. çözüm memo üzerine kurulabilir. Yollar da lazımsa 1, 2, 3 ve 5. maddelerle gidilir.

## 6. Önerilen sıra

1. T1, T2, T3
2. B1, B3, B5
3. C1 (yön enum'u), C4 (global tarama tipi)
4. Bölüm 4, Adım A
5. Senin 3. çözümün, Adım B temelinde
6. C2, C7, C8 ve kalanlar
7. C13 (`master`'a birleştirme), README'ye ölçüm tablosu

## 7. Mid Java developer gözüyle

**Artılar**
- Problem özgün, algoritma gerçekten ilerlemiş. 2. çözümün `E + O <= 2` kuralı matematiksel olarak doğru ve 3. sınıf için iyi bir buluş.
- Sonuçlar bağımsız brute-force ile karşılaştırılmış.
- Strategy ve Template Method doğru yerde denenmiş.
- Sonradan eklenen kısım (`persistence`, `PathCodec`, batch insert, checkpoint/resume) çekirdekten belirgin şekilde daha olgun. Gelişim commit geçmişinden okunuyor.

**Eksiler**
- Testler kırmızı kalmış ve CI olmadığı için fark edilmemiş.
- Fazla nesne, fazla sınıf: tek bir yön kontrolü 5-6 sınıftan geçiyor.
- Durum çok yere dağılmış (`Game`, `Player`, `Robot`, `RoadMemory`, `Move`), bir hamleyi takip etmek zor.
- `Main` büyümüş, isimlerde yazım hataları var, 3. çözüm yarım.

**Puanlar (10 üzerinden, benim değerlendirmem)**

| Bakış | Puan | Neden |
|---|---:|---|
| İnsan kaynakları | 7 | Hikâyesi, README'si ve canlı demosu var. `master` eski olduğu için vitrin zayıf. |
| Mid developer | 6,5 | Algoritma, veritabanı ve checkpoint etkileyici. Çekirdek kod zor okunuyor. |
| Senior developer | 5,5 | Kırmızı testler, global durum, sıcak döngüde nesne üretimi ve dağınık sorumluluklar puan kırar. |

Sadece öğrenci projesi olarak bakarsam 8 verirdim. Bölüm 6'daki ilk beş adım bitince senior puanının 7,5 civarına çıkmasını beklerim.
