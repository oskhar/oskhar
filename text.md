Error tersebut terjadi karena ada **karakter tersembunyi (**`\302\203`**) sebelum** `PGPASSWORD` yang kemungkinan terbawa saat copy-paste ke Git Bash.

Selain itu, terdapat typo `PPGPASSWORD`, seharusnya `PGPASSWORD`. Ini bukan masalah koneksi PostgreSQL.

Supaya lebih aman, pisahkan deklarasi environment variable dengan command eksekusi.

### **1. Atur environment variable**

Ketik manual kedua command berikut di Git Bash:

```
export PGPASSWORD='Testing1'
export PGCLIENTENCODING='UTF8'
```

### **2. Tes koneksi PostgreSQL**

```
./psql.exe -h 10.174.6.179 -p 5432 -U velo -d transactions -w -c "SELECT current_database(), current_user;"
```

Jika berhasil, hasilnya seperti ini:

```
 current_database | current_user
------------------+--------------
 transactions     | velo
(1 row)
```

### **3. Jalankan export database untuk audit**

Copy-paste seluruh blok berikut. Saya juga menyederhanakan command menjadi satu baris eksekusi agar tidak bermasalah dengan karakter backslash.

```
./psql.exe -h 10.174.6.179 -p 5432 -U velo -d transactions -X -w -q -A -t -v ON_ERROR_STOP=1 > "$HOME/Documents/bill_payment_corp_id_audit.txt" <<'SQL'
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
    ls -lh "$HOME/Documents/bill_payment_corp_id_audit.txt"
else
    echo "Export gagal!"
fi
```

### **4. Hapus password dari environment setelah selesai**

```
unset PGPASSWORD
```

### **5. Lokasi hasil export**

```
C:\Users\muhamad.mubarok\Documents\bill_payment_corp_id_audit.txt
```

Untuk membuka hasilnya langsung:

```
notepad.exe "$HOME/Documents/bill_payment_corp_id_audit.txt"
```

**Catatan:** Pastikan saat paste tidak ikut menyalin karakter `$` dari terminal. Gunakan `Shift + Insert` atau klik kanan → Paste di Git Bash.

Saya tetap menggunakan asumsi bahwa `bill_payment_corp_id` adalah schema di dalam database `transactions`. Command bersifat read-only dan tidak mengubah data, tetapi tetap membutuhkan izin SELECT pada seluruh tabel target. Password yang diketik langsung juga dapat tersimpan dalam shell history.