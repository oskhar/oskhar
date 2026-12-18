# Dokumentasi Lengkap — Report VA TRX HISTORY (onebcreport)

## 1. Ringkasan

Report **VA TRX HISTORY** (nama file report: `VA Transaction History.rml` dan `VA Transaction History CSV.rml`, section title "VA Transaction History") adalah laporan transaksi Virtual Account (VA) yang merangkum data histori transaksi VA dalam rentang tanggal tertentu. Laporan tersedia dalam dua format keluaran: PDF (landscape) dan CSV (comma-separated). Data utama berasal dari stored procedure `ONEBCTRX.SP_VA_TRX_HISTORY_S` pada database Oracle `onebcdb`, diakses melalui connection pool `onebctrx.pool`.

## 2. File terkait di repository onebcreport

| Path (relatif repo) | Peran |
|---|---|
| `Report/Virtual Account/VA Transaction History.rml` | Definisi report PDF (landscape A4, 9 kolom). |
| `Report/Virtual Account/VA Transaction History CSV.rml` | Definisi report CSV (9 kolom, qualifier `"`, separator `,`). |
| `DataSource/Virtual Account/SP_VA_TRX_HISTORY_S.ds` | DataSource JDBC yang memanggil stored procedure `ONEBCTRX.SP_VA_TRX_HISTORY_S(?,?,?,?,?,?)`. |
| `ConnectionPool/onebctrx.pool` | Connection pool Oracle yang dipakai DataSource (user `onebctrx`, DB `onebcdb` di `10.111.141.2:1521`). |

## 3. Alur kerja report

1. Pengguna memasukkan parameter input: `USER_CD`, `ACCOUNT_NO`, `DATE_FROM`, `DATE_TO`, `VA_CD`, `ORG_CD`.
2. Report engine (ElixirReport/RML) membangun DataSource `SP_VA_TRX_HISTORY_S` dan meneruskan parameter ke stored procedure:
   - `DATE_FROM` (String)
   - `DATE_TO` (String)
   - `ACCOUNT_NO` (String)
   - `VA_CD` (String)
   - `ORG_CD` (String)
   - Output cursor `oracle.jdbc.driver.OracleTypes.CURSOR`
3. Stored procedure mengeksekusi query histori transaksi VA di skema `ONEBCTRX` dan mengembalikan result set (cursor) yang berisi kolom-kolom yang didefinisikan di schema DataSource.
4. Report engine merender result set ke format PDF/CSV sesuai layout, menampilkan kolom-kolom yang dipetakan.

Catatan: implementasi SQL stored procedure `SP_VA_TRX_HISTORY_S` berada di database Oracle (skema `ONEBCTRX`) dan tidak tersedia di repository ini; kueri internalnya tidak dapat diinspeksi secara statis dari repo ini.

## 4. Parameter input report

| Parameter | Tipe | Sumber | Keterangan |
|---|---|---|---|
| `USER_CD` | String | Context aplikasi/report runner | Identitas pengguna yang mencetak (dipakai footer "Printed By"). |
| `ACCOUNT_NO` | String | Input pengguna / filter | Nomor akun; opsional (diteruskan ke SP). |
| `DATE_FROM` | String | Input pengguna | Tanggal awal rentang. |
| `DATE_TO` | String | Input pengguna | Tanggal akhir rentang. |
| `VA_CD` | String | Input pengguna / filter | Kode VA; opsional. |
| `ORG_CD` | String | Input pengguna / context | Kode organisasi untuk scope data. |

## 5. Schema DataSource — kolom output dan sumber datanya

DataSource `SP_VA_TRX_HISTORY_S` mengembalikan 9 kolom. Semua kolom nullable (Yes). Sumber data akhir (tabel/view/relasi) berada di dalam stored procedure Oracle yang tidak ada di repo; yang dapat dipastikan dari repo adalah kontrak kolom dan mapping ke tampilan.

| # | Kolom | Tipe | Sumber data (kontrak) | Tampilan di report |
|---|---|---|---|---|
| 1 | `VA_NUMBER` | String | Hasil query SP (nomor VA lengkap) | VA Number |
| 2 | `MEMBER_NAME` | String | Hasil query SP (nama member pemilik VA) | Member Name |
| 3 | `TRANSACTION_DATE` | String | Hasil query SP (tanggal transaksi) | Transaction Date |
| 4 | `REMARK1` | String | Hasil query SP (remark host 1) | Remark 1 |
| 5 | `REMARK2` | String | Hasil query SP (remark host 2) | Remark 2 |
| 6 | `REMARK3` | String | Hasil query SP (remark host 3) | Remark 3 |
| 7 | `AMOUNT` | Double | Hasil query SP (nilai transaksi) | Amount (format number, 2 desimal, grouping) |
| 8 | `VATRTXDR` | Double | Hasil query SP (drilldown/flag nilai) | Tidak ditampilkan di kolom report utama (field tersedia di schema) |
| 9 | `CHANNEL` | String | Hasil query SP (channel transaksi, mis. ATM) | Channel |
| 10 | `TRANSACTION_TYPE` | String | Hasil query SP (tipe transaksi host) | Transaction Type |

Catatan: kolom `VATRTXDR` ada di schema DataSource tetapi tidak dipakai pada layout report (tidak ada field binding di RML). Kemungkinan dipakai untuk keperluan drilldown/legacy.

## 6. Mapping kolom report (urutan tampilan)

Header report (page header) — urutan kolom:
1. Transaction Date ← `TRANSACTION_DATE`
2. Channel ← `CHANNEL`
3. Transaction Type ← `TRANSACTION_TYPE`
4. VA Number ← `VA_NUMBER`
5. Member Name ← `MEMBER_NAME`
6. Remark 1 ← `REMARK1`
7. Remark 2 ← `REMARK2`
8. Remark 3 ← `REMARK3`
9. Amount ← `AMOUNT`

Detail row menampilkan field-field di atas dengan styling striping (baris genap putih, ganjil abu-abu) dan border bawah pada baris terakhir.

## 7. Koneksi database / sumber infrastruktur

- Driver: `oracle.jdbc.driver.OracleDriver`
- URL: `jdbc:oracle:thin:@10.111.141.2:1521:onebcdb`
- User: `onebctrx`
- Password: `onebctrx` (tersimpan di pool file; rahasia — jangan disebarkan)
- Pool: min 3, max 15, expiry 7200s, acquire retry 10 kali, delay 1000ms, increment 3.
- Stored procedure: `ONEBCTRX.SP_VA_TRX_HISTORY_S` (callable statement), output cursor Oracle.
- Mode: read-only, auto-commit Yes.

## 8. Format keluaran

### PDF
- Kertas: ISO A4, Landscape, margin 720.
- Judul: "VIRTUAL ACCOUNT TRANSACTION SUMMARY REPORT".
- Header tabel merah dengan teks putih; detail striping abu-abu/putih.
- Footer: Printed By (USER_CD), Printed On (timestamp), nomor halaman "X of Y", disclaimer "This is computer-generated and does not require Bank's signature".
- Logo: `repository:/OneBCReport/img/OCBC_Logo_new.jpg`.

### CSV
- Separator: koma (`,`), qualifier: `"`.
- Encoding: UTF-8.
- Header row + detail rows; remark null diubah menjadi spasi (`" "`) via script.
- Semua kolom sama dengan PDF.

## 9. Keterbatasan inspeksi statis

- Stored procedure `ONEBCTRX.SP_VA_TRX_HISTORY_S` dan tabel/view yang digunakan di dalamnya (skema ONEBCTRX) tidak tersedia di repository ini; sumber data baris per kolom (tabel master VA, tabel transaksi, relasi) tidak dapat diidentifikasi tanpa akses DB/metode lain.
- `VATRTXDR` tidak digunakan di layout report; tujuan pastinya tidak diketahui dari repo.
- Parameter `ACCOUNT_NO`/`VA_CD`/`ORG_CD` disaring di dalam SP; logika filter (inclusive/exclusive, scoping org) tidak dapat diverifikasi dari repo.

## 10. Catatan keamanan

File connection pool menyimpan kredensial DB (`onebctrx`/`onebctrx`) dalam plaintext di `ConnectionPool/onebctrx.pool`. Per repository security policy, kredensial tidak boleh disebarkan di luar. Dokumen ini mencatat lokasi saja.
