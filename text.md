Untuk kebutuhan audit, lebih cocok menggunakan `psql.exe` yang sudah tersedia di PostgreSQL Portable, bukan `pg_dump.exe`.

Kamu hanya membutuhkan informasi tabel, nama kolom, dan seluruh isi data. Jadi, kita bisa menghilangkan DDL, index, constraint, trigger, ownership, privilege, serta sintaks `INSERT` yang tidak diperlukan.

Output cukup berupa file `.txt` dengan isi data berformat CSV agar ringan dan mudah dibaca, tanpa perlu aplikasi database untuk membukanya.

## **1. Command siap copy-paste**

Buka **Windows PowerShell**, bukan CMD, kemudian copy-paste seluruh command berikut:

```
cd "C:\Users\muhamad.mubarok\Documents\postgresql-18.7-4-windows-x64-binaries\pgsql\bin"

$env:PGPASSWORD = "Testing1"
$env:PGCLIENTENCODING = "UTF8"

@'
BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY;

SET LOCAL TIME ZONE 'Asia/Jakarta';
SET LOCAL row_security = off;

SELECT
    format('SELECT %L AS "TABLE"', n.nspname || '.' || c.relname),
    format('COPY (SELECT * FROM ONLY %I.%I) TO STDOUT WITH (FORMAT CSV, HEADER TRUE)', n.nspname, c.relname)
FROM pg_catalog.pg_class c
JOIN pg_catalog.pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname = 'bill_payment_corp_id'
AND c.relkind IN ('r', 'p')
ORDER BY c.relname
\gexec

COMMIT;
'@ | .\psql.exe `
    -h 10.174.6.179 `
    -p 5432 `
    -U velo `
    -d transactions `
    -X -w -q --csv `
    -v ON_ERROR_STOP=1 `
    -o "C:\Users\muhamad.mubarok\Documents\bill_payment_corp_id_audit.txt" `
    -f -

if ($LASTEXITCODE -eq 0) {
    Write-Host "Export selesai."
} else {
    Write-Host "Export gagal. Periksa error, file mungkin tidak lengkap."
}

Remove-Item Env:PGPASSWORD
```

Command tersebut otomatis menggunakan password tanpa meminta input tambahan. `COPY TO STDOUT` digunakan untuk mengekspor data secara langsung, sedangkan `\gexec` menjalankan query ekspor untuk setiap tabel secara otomatis.

PostgreSQL+1

## **2. Contoh hasil export**

File `bill_payment_corp_id_audit.txt` akan memiliki format seperti berikut (data ilustrasi):

```
TABLE
bill_payment_corp_id.customers
id,name,status,created_at
1,Andi,ACTIVE,2026-12-01
2,Budi,ACTIVE,2026-12-02
3,Rudi,INACTIVE,2026-12-03
TABLE
bill_payment_corp_id.transactions
id,customer_id,amount,status
1,1,150000,SUCCESS
2,2,250000,PENDING
3,1,500000,FAILED
TABLE
bill_payment_corp_id.payment_methods
id,code,name
1,VA,Virtual Account
2,TRF,Bank Transfer
```

Lokasi hasil export:

```
C:\Users\muhamad.mubarok\Documents\bill_payment_corp_id_audit.txt
```

## **3. Informasi yang diekspor**

Nama schema

Seluruh nama tabel

Seluruh nama kolom

Seluruh isi data

Header kolom pada tabel kosong

CREATE TABLE

INSERT INTO

ALTER TABLE

Index dan constraint

Trigger dan function

Ownership dan privilege

Tipe data kolom

## **4. Keamanan saat export**

Command ini sudah menggunakan beberapa konfigurasi yang sesuai untuk audit:

|Konfigurasi|Manfaat|
|---|---|
|`READ ONLY`|Tidak melakukan perubahan data|
|`REPEATABLE READ`|Menggunakan snapshot data yang konsisten|
|`COPY TO STDOUT`|Ekspor efisien tanpa sintaks SQL berulang|
|`UTF8`|Mendukung karakter Unicode|
|`Asia/Jakarta`|Menyesuaikan timezone koneksi|
|`ON_ERROR_STOP`|Menghentikan proses jika terjadi error|
|`row_security = off`|Mencegah hasil audit diam-diam terfilter oleh RLS|

**Catatan:** Saya tetap mengasumsikan `bill_payment_corp_id` adalah schema di database `transactions`. Ekspor mencakup tabel biasa dan tabel partisi, bukan view. Saya belum menguji command ini terhadap server kamu secara langsung.

Karena ini merupakan database transaksi, pastikan file audit disimpan di lokasi yang memiliki akses terbatas. Password juga akan tersimpan dalam history PowerShell meskipun environment variable sudah dihapus.

Format ini jauh lebih minimalis daripada `pg_dump` biasa dan sesuai untuk kebutuhan audit maupun analisis data tanpa harus melakukan restore database.