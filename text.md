Karena kamu menggunakan **Git Bash di Windows**, sintaks `$env:PGPASSWORD` milik PowerShell memang tidak akan berfungsi. Gunakan environment variable dengan sintaks Bash dan path Windows dalam format `/c/Users/...`.

## **Command siap copy-paste ke Git Bash**

```
cd "/c/Users/muhamad.mubarok/Documents/postgresql-18.7-4-windows-x64-binaries/pgsql/bin"

PGPASSWORD='Testing1' PGCLIENTENCODING=UTF8 ./psql.exe \
  -h 10.174.6.179 \
  -p 5432 \
  -U velo \
  -d transactions \
  -X -w -q -A -t \
  -v ON_ERROR_STOP=1 \
  > "/c/Users/muhamad.mubarok/Documents/bill_payment_corp_id_audit.txt" <<'SQL'

BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY;

SET LOCAL TIME ZONE 'Asia/Jakarta';
SET LOCAL row_security = off;

SELECT
    format('SELECT %L', 'TABLE: ' || n.nspname || '.' || c.relname),
    format(
        'COPY (SELECT * FROM ONLY %I.%I) TO STDOUT WITH (FORMAT CSV, HEADER TRUE)',
        n.nspname,
        c.relname
    )
FROM pg_catalog.pg_class c
JOIN pg_catalog.pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname = 'bill_payment_corp_id'
AND c.relkind IN ('r', 'p')
ORDER BY c.relname
\gexec

COMMIT;
SQL

if [ $? -eq 0 ]; then
    echo "Export berhasil!"
else
    echo "Export gagal! File mungkin tidak lengkap."
fi
```

Password otomatis digunakan tanpa prompt dan environment variable tersebut hanya berlaku selama proses `psql.exe` berjalan.

## **Contoh hasil export**

```
TABLE: bill_payment_corp_id.customers
id,name,status
1,Andi,ACTIVE
2,Budi,INACTIVE
TABLE: bill_payment_corp_id.transactions
id,customer_id,amount,status
1,1,150000,SUCCESS
2,2,250000,FAILED
TABLE: bill_payment_corp_id.payment_methods
id,code,name
1,VA,Virtual Account
2,TRF,Bank Transfer
```

## **Lokasi dan ukuran file**

Untuk memeriksa apakah file berhasil dibuat:

```
ls -lh "/c/Users/muhamad.mubarok/Documents/bill_payment_corp_id_audit.txt"
```

Untuk membuka hasil export menggunakan Notepad:

```
notepad.exe "C:/Users/muhamad.mubarok/Documents/bill_payment_corp_id_audit.txt"
```

## **Karakteristik export**

- Otomatis mendeteksi seluruh tabel dalam schema `bill_payment_corp_id`.
    
- Mengekspor nama tabel, nama kolom, dan seluruh data.
    
- Tidak menyertakan sintaks SQL, DDL, index, constraint, maupun metadata tambahan.
    
- Tidak membutuhkan installer atau dependency tambahan selain PostgreSQL Portable yang sudah tersedia.
    
- Menggunakan transaksi read-only dengan snapshot konsisten.
    
- Password tidak perlu dimasukkan secara manual.
    
- Tidak melakukan perubahan pada database.
    

**Catatan:** command ini belum diuji langsung pada server kamu. View dan partisi yang berada di luar schema target tidak disertakan. Jika akun tidak memiliki izin membaca seluruh data, termasuk karena kebijakan RLS, proses akan berhenti dengan error. Password juga dapat tersimpan dalam history Git Bash, jadi amankan kredensial dan file hasil audit tersebut.