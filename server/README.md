# Sunucuda sıralı koşu

Algoritmalar tek tek ve tek thread'le koşar. Her haritada önce `UNIQUE`, hemen ardından `ALL` çözülür; `UNIQUE`'te biten kareler `ALL`'da tekrar hesaplanmaz. 8x8 ve üstünde yalnız `UNIQUE` koşar, tüm tahtanın toplamı çarpanlarla ondan çıkar.

| Sıra | Harita | Algoritma | Süre |
|---|---|---|---|
| 1 | 5x5, 6x6 | 3h, 3, 2, 1 | bitene kadar |
| 2 | 7x7 | 3h, 3, 2 | bitene kadar |
| 3 | 10x10 | 3 | 1 gün |
| 4 | 9x9 | 2 | 1 gün |
| 5 | 7x7 | 1 | 1 gün |
| 6 | 8x8 | 3h | bitene kadar (yıllar) |
| 7 | 8x8, sonra 9x9 | 3 | bitene kadar (yıllar) |
| 8 | 8x8 | 2 | bitene kadar |

`3h`, 3. algoritmanın hızlı hâlidir ve en fazla 8x8 çözer; 9x9 ve 10x10'da `3` koşar. `3h` yarıda kesilip devam ederse çözüm sayısı aynı kalır, adım sayısı çok az artabilir.

## Kurulum

```bash
cd <proje klasörü>/server
cp .env.example .env
nano .env                          # DB_SIFRESI satırını değiştir
docker compose up -d --build
docker compose logs -f cozucu      # izlemekten Ctrl+C ile çık, koşu devam eder
```

## Kullanım

| İş | Komut (`server` klasöründe) |
|---|---|
| Durdur, son checkpoint'i yaz | `docker compose stop` |
| Kaldığı yerden devam et | `docker compose start` |
| Başka algoritma, harita veya sıra | `.env` içinde `PLAN`, sonra `docker compose up -d` |
| Kodu güncelle, kaldığı yerden sür | `git pull`, sonra `docker compose up -d --build` |
| Sonuçlar | `sonuclar/sonuclar.html`, `.json`, `.csv` |
| CPU ve RAM | `docker stats --no-stream` |

`docker compose down` veriyi silmez. **`docker compose down -v` bütün sonuçları ve checkpoint'leri siler.**

## Sırayı ve süreleri değiştirmek

Sıra tek ayardır, `.env` içindeki `PLAN`:

```
PLAN=5,6:3h,3,2,1 7:3h,3,2 10:3@24h 9:2@24h 7:1@24h 8:3h,3 9:3 8:2
```

Her adım `haritalar:algoritmalar` şeklindedir, adımlar boşlukla ayrılır ve yazıldığı sırayla koşar. Sona eklenen `@24h` süre sınırıdır (`h` saat, `m` dakika, `s` saniye), yoksa bitene kadar koşar.

Süresi dolan harita bitmiş sayılmaz, son checkpoint'i saklanır. Sınırı yükseltirsen ya da silersen oradan devam eder.

**Yeni algoritma eklemek:** planda istediğin yere yaz. Yarım kalan eskiler sırası gelince son checkpoint'inden sürer, hiçbir kayıt silinmez.

## Checkpoint aralığı

| Harita | Aralık |
|---|---|
| 5x5 | her çözüm |
| 6x6 | 100 bin çözümde bir |
| 7x7 | 1 milyon çözümde bir |
| 8x8 | 100 milyon çözümde bir |
| 9x9, 10x10 | 1 milyar çözümde bir |

Çözüm seyrekse en geç 10 dakikada bir kayıt alınır. Kayıt süresi çözme süresine katılmaz, ayrı tutulur.
