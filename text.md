Berdasarkan connection JDBC yang kamu berikan, konfigurasi PostgreSQL-nya adalah:

|Parameter|Nilai|
|---|---|
|Host|`10.174.6.179`|
|Port|`5432`|
|Database|`transactions`|
|Schema (asumsi)|`bill_payment_corp_id`|
|Username|`velo`|
|Format backup|`.sql` (Plain SQL)|
|PostgreSQL Client|18.7 Portable|

**Perhatikan:** berdasarkan JDBC URL, nama database sebenarnya adalah `transactions`. Saya mengasumsikan `bill_payment_corp_id` merupakan schema di dalam database tersebut.

## **1. Backup melalui Windows CMD**

Buka CMD, kemudian jalankan:

```
cd /d "C:\Users\muhamad.mubarok\Documents\postgresql-18.7-4-windows-x64-binaries\pgsql\bin"
```

Cek apakah executable berfungsi:

```
pg_dump.exe --version
```

Kemudian jalankan full backup schema beserta datanya:

```
pg_dump.exe -h 10.174.6.179 -p 5432 -U velo -d transactions -n bill_payment_corp_id -F p -v -W -f "C:\Users\muhamad.mubarok\Documents\bill_payment_corp_id.sql"
```

Masukkan password ketika diminta. Password memang tidak akan terlihat saat diketik.

## **2. Command backup yang direkomendasikan**

Jika backup akan digunakan untuk restore ke PostgreSQL lain, gunakan:

```
pg_dump.exe ^
  --host=10.174.6.179 ^
  --port=5432 ^
  --username=velo ^
  --dbname=transactions ^
  --schema=bill_payment_corp_id ^
  --format=plain ^
  --no-owner ^
  --no-privileges ^
  --strict-names ^
  --verbose ^
  --password ^
  --file="C:\Users\muhamad.mubarok\Documents\bill_payment_corp_id.sql"
```

|Parameter|Fungsi|
|---|---|
|`--schema`|Hanya backup schema yang ditentukan|
|`--format=plain`|Menghasilkan file SQL|
|`--no-owner`|Mengabaikan kepemilikan objek asli|
|`--no-privileges`|Mengabaikan konfigurasi GRANT dan REVOKE|
|`--strict-names`|Memastikan schema yang ditentukan ditemukan|
|`--verbose`|Menampilkan progres backup|
|`--password`|Meminta password secara interaktif|

Hapus `--no-owner` dan `--no-privileges` apabila ingin mempertahankan konfigurasi ownership dan privilege aslinya.

## **3. Variasi command backup**

**Struktur saja, tanpa data:**

```
pg_dump.exe -h 10.174.6.179 -p 5432 -U velo -d transactions -n bill_payment_corp_id --schema-only -F p -v -W -f "schema_only.sql"
```

**Data saja, tanpa struktur:**

```
pg_dump.exe -h 10.174.6.179 -p 5432 -U velo -d transactions -n bill_payment_corp_id --data-only -F p -v -W -f "data_only.sql"
```

**Seluruh database transactions, termasuk semua schema:**

```
pg_dump.exe -h 10.174.6.179 -p 5432 -U velo -d transactions -F p -v -W -f "transactions.sql"
```

## **4. Verifikasi sebelum backup**

Jalankan SQL berikut di DBeaver untuk memastikan nama database, versi server, dan keberadaan schema:

```
SELECT current_database(), version();

SELECT schema_name
FROM information_schema.schemata
WHERE schema_name = 'bill_payment_corp_id';
```

Setelah backup selesai, cek exit code melalui CMD:

```
echo %ERRORLEVEL%
```

Jika hasilnya `0`, proses dump berhasil.

**Catatan keamanan:** saya sengaja tidak memasukkan password secara langsung ke command agar tidak tersimpan dalam command history. Backup schema juga belum tentu menyertakan dependency dari schema lain. Untuk memastikan backup layak digunakan sebagai recovery, tetap lakukan test restore pada database terpisah.