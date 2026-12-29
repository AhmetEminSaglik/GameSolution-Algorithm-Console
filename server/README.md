# Sunucuda sıralı koşu

Algoritmalar tek tek ve tek thread'le koşar. Sıra en yeni algoritmadan başlar: 3, sonra 2, sonra 1. Her algoritma 5x5, 6x6 ve 7x7'yi sırayla bitirir. Her haritada önce `UNIQUE`, hemen ardından `ALL` çözülür; `UNIQUE`'te biten kareler `ALL`'da tekrar hesaplanmaz.

1. algoritmanın 7x7'si en sonda ve aylar sürer.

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
| Başka algoritma, harita veya sıra | `.env` içinde `ALGO`, `GRID`, `MAP`, sonra `docker compose up -d` |
| Kodu güncelle, kaldığı yerden sür | `git pull`, sonra `docker compose up -d --build` |
| Sonuçlar | `sonuclar/sonuclar.html`, `.json`, `.csv` |
| CPU ve RAM | `docker stats --no-stream` |

`docker compose down` veriyi silmez. **`docker compose down -v` bütün sonuçları ve checkpoint'leri siler.**

## Sonradan yeni algoritma eklemek

Yeni algoritma `ALGO` listesinin başına yazılır, örneğin `ALGO=4,3,2,1`. Koşu ondan başlar, bütün haritaları bitince yarım kalan eski algoritma son checkpoint'inden sürer. Eski sonuçlar ve checkpoint'ler silinmez.

## Checkpoint aralığı

| Harita | Aralık |
|---|---|
| 5x5 | her çözüm |
| 6x6 | 100 bin çözümde bir |
| 7x7 ve 8x8 | 1 milyon çözümde bir |

Çözüm seyrekse en geç 10 dakikada bir kayıt alınır. Kayıt süresi çözme süresine katılmaz, ayrı tutulur.
