# Pratinjau diff dokumentasi MS Cardless

Perubahan menambahkan sembilan dokumen di folder `docs/`. Diff dibuat dari file baru terhadap `/dev/null` karena workspace tidak memiliki metadata Git.

````diff
diff --git a/docs/README.md b/docs/README.md
new file mode 100644
index 0000000..5a5dbe4
--- /dev/null
+++ b/docs/README.md
@@ -0,0 +1,24 @@
+# Dokumentasi MS Cardless
+
+MS Cardless adalah layanan Cash Withdrawal untuk nasabah korporasi Indonesia. Staf menetapkan cabang pengambilan per organisasi melalui workflow maintenance. Nasabah membuat instruksi penarikan, memproses otorisasi, dan melihat hasil registrasi teller order. Pengambilan tunai fisik berlangsung di cabang. Kode layanan mencakup registrasi ke Branch API, inquiry, detail mobile, dan unduhan advice.
+
+| Dokumen | Isi |
+| --- | --- |
+| [Arsitektur dan penyimpanan](arsitektur-dan-data.md) | Komponen Spring, sistem terhubung, identifier, tabel, dan migrasi |
+| [Kontrak API](api.md) | Seluruh pemetaan controller, parameter, payload, respons, dan konteks akses |
+| [Cash Withdrawal Setup](setup.md) | Master cabang, ADD, UPDATE, DELETE, bulk delete, approval, dan cleanup |
+| [Transaksi korporasi](transaksi.md) | Draft, submit, resubmit, TAC/2FA, checker, cancel, recall, dan status ITS |
+| [Tanggal pengambilan](tanggal-pengambilan.md) | Cut-off, kalender hari kerja, fallback, dan contoh hitung |
+| [Callback dan posting](callback-dan-posting.md) | Event Kafka, transisi, kontrak Branch API, serta hasil teller order |
+| [Inquiry, mobile, dan advice](inquiry-mobile-dan-advice.md) | Task List, Statuses, konfigurasi layar, audit, dan laporan |
+| [Konfigurasi, error, dan penelusuran](konfigurasi-dan-operasional.md) | Pengaturan local/SIT, kode error, korelasi, dan batas hasil verifikasi |
+
+## Urutan proses
+
+1. Staf mencari cabang aktif, mengajukan setup organisasi, dan menyelesaikan approval melalui Staff Workflow.
+2. Maker membuka daftar cabang yang diizinkan untuk organisasinya, memasukkan rekening, nominal, tanggal, dan data pengambil. Maker dapat menyimpan draft atau langsung submit.
+3. Cardless menghitung tanggal akhir di server, membuat Bank Ref No saat diperlukan, dan mengirim transaksi ke Customer Workflow. Single Access dan approval oleh authorizer menggunakan TAC sesuai konfigurasi.
+4. Cardless menerapkan perubahan dari workflow dan memanggil Branch API pada jalur posting yang berlaku. Teller order berstatus siap diambil setelah registrasi berhasil.
+5. Pengguna melihat transaksi melalui inquiry, Task List, atau Statuses. Mobile merender konfigurasi layar dari database. Unduhan advice menggabungkan data ITS dan audit trail.
+
+Dokumentasi mengikuti kode dan konfigurasi yang tersedia di workspace. Bentuk respons dari SDK dan keberhasilan operasional antarlayanan bergantung pada konfigurasi runtime. Contoh payload memakai data fiktif.
diff --git a/docs/api.md b/docs/api.md
new file mode 100644
index 0000000..42145da
--- /dev/null
+++ b/docs/api.md
@@ -0,0 +1,87 @@
+# Kontrak API Cardless
+
+## Daftar endpoint
+
+Jalur berikut relatif terhadap aplikasi dan mengikuti anotasi Spring MVC. Prefix gateway, jika ada, ditentukan oleh deployment. Semua POST di tabel memakai `application/json`.
+
+| Metode | Jalur | Input | Respons sukses |
+| --- | --- | --- | --- |
+| GET | `/v1/branches` | `search`, pagination. Ukuran default 50 | 200, `Page<BranchDto>` |
+| POST | `/v1/cash-withdrawal/end-date` | Body opsional, lihat [tanggal pengambilan](tanggal-pengambilan.md) | 200, `CashWithdrawalEndDateResponse` |
+| GET | `/v1/cash-withdrawal-setup` | `orgId`, `branchName`, pagination. Ukuran default 10 | 200, `Page<CashWithdrawalSetupResponse>` |
+| GET | `/v1/cash-withdrawal-setup/branches` | Organisasi dari konteks request | 200, array `BranchDetail`, termasuk `[]` |
+| GET | `/v1/cash-withdrawal-setup/{id}` | UUID setup | 200, `CashWithdrawalSetupResponse` |
+| POST | `/v1/cash-withdrawal-setup/actions/{actionType}` | Aksi staff workflow, lazimnya `SUBMIT`, dan body setup | 201, `ActionResponseDTO` |
+| POST | `/v1/cash-withdrawal-setup/actions/{actionType}/{workflowTaskId}` | Aksi seperti `APPROVE`, `REJECT`, `RECALL`, UUID task, dan body setup | 200, `ActionResponseDTO` |
+| POST | `/v1/cash-withdrawal-setup/bulk-delete` | Array detail setup dengan `id` per item | 200, `CashWithdrawalSetupBulkDeleteResponse` |
+| GET | `/v1/cash-withdrawal/transactions` | `status`, `debitAccountNo`, `startDateFrom`, `startDateTo`, pagination. Ukuran default 10 | 200, `Page<CashWithdrawalTrxResponse>` |
+| GET | `/v1/cash-withdrawal/transactions/{id}` | UUID transaksi dan organisasi dari konteks request | 200, `CashWithdrawalTrxResponse` |
+| POST | `/v1/cash-withdrawal/transactions/actions/{actionType}` | `SAVE`, `EDIT`, `SUBMIT`, `CANCEL`, `RECALL` dan body transaksi | 201 untuk `SAVE` baru. Aksi lain 200. Body `CashWithdrawalTrxActionResponseDTO` |
+| POST | `/v1/cash-withdrawal/transactions/actions/transit/{actionType}` | `AUTH_APPROVE`, `AUTH_REJECT`, `APPROVE`, atau `REJECT` dan body berisi `transactionRecordGroupId` | 200, `CashWithdrawalTrxActionResponseDTO`, termasuk TAC challenge |
+| GET | `/v1/cash-withdrawal/transactions/task-detail/{taskListId}` | UUID task | 200, envelope SDK alerts dengan `WorkflowTaskWithHistoryDTO` |
+| GET | `/v1/cash-withdrawal/transactions/statuses-detail/{transactionRecordGroupId}` | UUID grup yang juga menjadi ID transaksi pada grup baru | 200, envelope SDK alerts dengan `CashWithdrawalTrxDTO` |
+| GET | `/v1/cash-withdrawal/transactions/download/statuses-advice/{trxRecordGroupId}` | UUID grup dan konteks request, termasuk `x-language` | 200, byte UTF-8 dari teks Base64 |
+| GET | `/v1/mobile-cw/task/detail/{taskListId}` | UUID task dan konteks request | 200, `BaseResponse<MobileBaseResponse>` lokal dengan `status: "SUCCESS"` dan `data` |
+
+Pagination menggunakan `Pageable` Spring Data (`page` mulai dari 0, `size`, dan `sort`). Master cabang mengurutkan menurut nama di query. Daftar setup mencocokkan sebagian nama cabang dan Org ID tanpa membedakan kapitalisasi. Daftar transaksi memfilter rekening dengan pencocokan sebagian dan tanggal mulai secara inklusif. `status` menerima nama enum atau `displayName` internal tanpa membedakan kapitalisasi. Label ITS seperti `PENDING AUTHORISATION` berasal dari pemetaan berbeda. Tanggal bisnis memakai `yyyy-MM-dd`.
+
+## Request dan respons setup
+
+Body `CashWithdrawalSetupRequestDTO` memiliki `workflowTaskId`, `operationType`, `remark`, dan `cashWithdrawalSetupDetailRequestDTO`. Detail memuat `id`, `orgId`, `subscriberName`, `workflowId`, `statusCode`, `branchIds` (array bilangan), dan `branches` (array `branchId` dan `branchName`). Kirim `branchIds` pada ADD dan UPDATE. UPDATE dan DELETE memakai `id` setup. Pada transisi, controller mengisi ID task dari URL dan service mengambil payload tersimpan.
+
+Contoh body ADD untuk `POST /v1/cash-withdrawal-setup/actions/SUBMIT`.
+
+```json
+{
+  "operationType": "ADD",
+  "remark": "Pendaftaran cabang pengambilan",
+  "cashWithdrawalSetupDetailRequestDTO": {
+    "orgId": "ORG-CONTOH",
+    "subscriberName": "Perusahaan Contoh",
+    "branchIds": [101, 102]
+  }
+}
+```
+
+`BranchDto` memakai `branchId` string. `BranchDetail` memakai `branchId` numerik, termasuk di respons setup bersama `id`, `orgId`, `subscriberName`, `workflowId`, dan `statusCode`. Respons aksi setup mengisi `operationType`, `remark`, `workflowTaskId`, `detail`, `date`, dan `context`. Bulk delete mengembalikan `totalProcessed`, `successCount`, `failureCount`, `successfulTasks`, dan `failedTasks`. Item membawa `id`, `orgId`, serta `workflowTaskId` jika berhasil atau `errorMessage` jika gagal.
+
+## Request dan respons transaksi
+
+Body `CashWithdrawalTrxRequestDTO` memuat ID transaksi `id`, `transactionRecordGroupId` (string UUID), `workflowTaskId`, `workflowStatus`, `workflowTaskVersion`, `remark`, `referenceNo`, detail, dan field TAC. Untuk SAVE/EDIT/SUBMIT, detail wajib tersedia. ID di detail dipakai bila tersedia. Jika kosong, service menyalin ID dari objek luar. Untuk CANCEL/RECALL dan aksi checker, alur aktif memerlukan `transactionRecordGroupId`. Anotasi checker mengizinkan body kosong pada binding, tetapi service langsung mengakses body.
+
+Contoh body SUBMIT baru, dengan rekening fiktif.
+
+```json
+{
+  "remark": "Pengajuan penarikan",
+  "cashWithdrawalTrxDetailRequestDTO": {
+    "debitAccountNo": "1234567890",
+    "debitAccountName": "Rekening Contoh",
+    "debitBranchCode": 101,
+    "debitAccountType": "S",
+    "currencyCode": "IDR",
+    "amount": 1500000,
+    "startDate": "2030-01-08",
+    "collectionBranchId": 101,
+    "collectorName": "Pengambil Contoh",
+    "personalIdType": "ID_CARD",
+    "personalIdNo": "ID-CONTOH",
+    "custRefNo": "CW-CONTOH-01",
+    "remarks": "Pengambilan di cabang"
+  }
+}
+```
+
+Detail juga menerima `endDate` dan `collectionBranchName`. Nilai yang digunakan service berasal dari perhitungan server dan lookup master cabang. `remark` adalah catatan aksi workflow, sedangkan `remarks` adalah keterangan transaksi. Tanggal server, setup aktif, dan master cabang memengaruhi validitas contoh.
+
+- Respons list dan detail mencakup `id`, `orgId`, `referenceNo`, `custRefNo`, nomor/nama rekening, mata uang/nominal, tanggal awal/akhir, ID/nama cabang, nama serta jenis/nomor identitas pengambil, `remarks`, `status`, `workflowTaskId`, `postingStatus`, `postingResponseCode`, `postingErrorDesc`, `postingLogRef`, serta metadata pengguna dan waktu buat/ubah. Waktu DTO memakai offset dan milidetik.
+- Respons aksi normal menambahkan `transactionRecordGroupId`, `workflowTaskId`, `workflowStatus`, `taskStatus` (customized status ITS), `context`, `operationType`, `remark`, dan `detail`. Builder mengisi `date` pada cabang respons tanpa task.
+- Respons challenge memuat field `authorizationStatus`, `authorizationId`, `authorizationTransactionId`, `authorizationTypeCode`, `availableAuthorizationTypeCode`, `challengeCode`, `maskedMobileNo`, `notifySoftToken`, dan `deviceName` jika tersedia. Kirim ID otorisasi dan ID transaksi otorisasi pada pengajuan berikutnya, dengan detail atau ID grup sesuai aksi.
+
+## Konteks request
+
+Kedua endpoint aksi transaksi menggunakan `@ValidatedCustEntitlementAction` dengan produk `CW` dan `actionType` dari URL. Aksi maker membaca atribut request Single Access yang diisi aspek entitlement. Organisasi untuk list, detail utama, dan update draft berasal dari `RequestHeader`. Staff Setup mengambil aktor dari konteks request dan Org ID target dari payload ADD. Daftar cabang untuk nasabah memakai Org ID sesi. Advice memanggil validasi organisasi dari library.
+
+Pemeriksaan akses pada checker V2, Statuses, Task List, dan mobile juga bergantung pada alur SDK/gateway yang digunakan. Implementasi lokal checker V2, Statuses, Task List, dan mobile memakai lookup transaksi berdasarkan ID tanpa predikat organisasi eksplisit pada lookup tersebut. Efektivitas otorisasi antarlapisan memerlukan verifikasi deployment.
+
+`postman.http` berisi rute lama untuk branch selection, Org inquiry, dan setup CRUD. Pemetaan controller di tabel menjadi acuan untuk versi kode ini. Lihat [katalog error](konfigurasi-dan-operasional.md#katalog-kode-error) untuk kode bisnis dan batas pemetaan HTTP.
diff --git a/docs/arsitektur-dan-data.md b/docs/arsitektur-dan-data.md
new file mode 100644
index 0000000..3504fbb
--- /dev/null
+++ b/docs/arsitektur-dan-data.md
@@ -0,0 +1,80 @@
+# Arsitektur dan penyimpanan
+
+Proyek Maven `ms-cardless` memiliki satu modul aplikasi `ms-cardless-svc` (Java 21, Spring Boot). Controller meneruskan request ke service domain. Service memakai Spring Data JPA untuk PostgreSQL serta SDK internal untuk ITS, sequence, workflow, dan entitlement. Kafka menangani callback dan pengiriman audit. BEI menyediakan binding REST untuk sejumlah integrasi.
+
+```mermaid
+flowchart LR
+    Staff[Staf maintenance] --> Cardless[Spring MVC dan service Cardless]
+    Corporate[Nasabah web dan mobile] --> Cardless
+    Cardless --> DB[(PostgreSQL Cardless dan ITS)]
+    Cardless --> StaffWF[Staff Workflow]
+    Cardless --> CustomerWF[Customer Workflow]
+    Cardless --> Entitlement[Customer Entitlement]
+    Cardless --> TAC[Customer Authorization]
+    Cardless --> Calendar[Calendar Command]
+    StaffWF --> Kafka[Kafka]
+    CustomerWF --> Kafka
+    Kafka --> Cardless
+    Cardless --> Branch[Branch Transaction API / SIBS]
+    Cardless --> Kafka
+    Kafka --> Audit[Audit Log]
+    Cardless --> Audit
+    Cardless --> Report[Report]
+```
+
+## Registrasi Spring dan integrasi
+
+- `MsCardlessApplication` mengaktifkan caching, Utility Core, ITS, sequence number, dan Audit SDK. Component scan meliputi paket Cardless, core, BEI, staff maintenance, workflow, audit, entitlement, serta sequence. Entity scan mencakup model Cardless dan BEI. Repository scan mencakup Cardless, sequence, ITS, dan BEI. Aplikasi menyediakan `ModelMapper` primary.
+- Kelas controller, service, repository, client, dan callback didaftarkan dengan stereotip Spring. `TrxConfig` mendaftarkan converter customized status untuk DTO ITS grup dan record, dengan `itsObjectMapper`. Untuk group converter, Java Time Module diregistrasikan pada mapper.
+- `CashWithdrawalClockConfig` menyediakan `Clock` berdasarkan zona konfigurasi jika bean `Clock` lain belum disediakan. End date dan validasi tanggal posting memakai bean ini. Generator Bank Ref memiliki clock zona default JVM.
+- `ExecutorConfig` menyediakan executor primary `fdAsyncServiceExecutor` dan bean `taskExecutor`. Audit transaksi memakai executor yang pertama melalui `CompletableFuture`, dengan propagasi MDC. Kedua executor memakai antrean 1000, kebijakan caller-runs ketika penuh, serta pengaturan graceful shutdown executor 60 detik.
+- Staff Workflow memakai library maintenance untuk start, detail, transit, payload, dan pembaruan ITS. Customer Workflow memakai `WorkflowRestClient` untuk start, task inquiry, dan penyelesaian sistem setelah posting. Jalur transit berbasis grup juga memakai HTTP POST melalui `CustomerWorkflowService` dan bean `restTemplateClient`.
+- Calendar, Audit Log inquiry, dan Report memakai BEI. TAC dan Branch API memakai Spring `RestClient` dengan JDK HTTP client. Detail timeout dan pemetaan properti ada di [konfigurasi](konfigurasi-dan-operasional.md).
+
+## Identifier
+
+| Pengenal | Pemakaian |
+| --- | --- |
+| Org ID | Owner organisasi pada setup dan transaksi. ADD setup mengambil dari detail staf, sedangkan transaksi baru mengambil dari request header. |
+| Customer ID / UUID organisasi | Claim customer ID yang diparse sebagai UUID untuk pengayaan DTO ITS. Field ini terpisah dari string Org ID. |
+| Setup ID | UUID row `cash_withdrawal_setup`, dipakai untuk inquiry detail, UPDATE, DELETE, dan bulk. |
+| Branch ID | Nomor bisnis unik pada `collection_branch.branch_id`. Join setup memakai nomor ini. Primary key row master berupa UUID. |
+| Workflow Task ID dan versi | Identitas dan revisi task yang dipakai pada transisi. Setup menyimpan link selama task tertunda. Transaksi menyimpan ID dan versi task. |
+| Transaction ID | UUID row instruksi penarikan. Untuk maintenance, ID transaksi workflow dibuat terpisah dari setup ID. |
+| Transaction Record Group ID | ID grup ITS. Pada transaksi pelanggan baru sama dengan Transaction ID. Grup maintenance memiliki ID yang dibuat terpisah. |
+| Transaction Record ID | UUID record individual ITS. Grup pelanggan baru memiliki satu record. |
+| Bank Ref No | Referensi unik penarikan, dibuat saat submit ketika masih kosong, dipakai pada payload Branch API. |
+| Customer Reference | `custRefNo` dari instruksi nasabah, diteruskan sebagai `customerRef` saat posting. Mobile membentuk label customer reference dengan aturan tersendiri. |
+| Authorization ID / Authorization Transaction ID | Pasangan korelasi challenge dan verifikasi TAC. |
+| Posting Log Ref | `logReff` hasil Branch API yang disalin ke row transaksi untuk penelusuran. |
+
+## Tabel domain
+
+| Tabel | Data dan hubungan |
+| --- | --- |
+| `cardless.collection_branch` | UUID, nomor bisnis `branch_id` unik, nama, `is_active`, dan metadata. Query master dan resolusi ID cabang aktif memakai `is_active`. |
+| `cardless.cash_withdrawal_setup` | UUID, `org_id` unik, subscriber, `workflow_id`, `sts_cd`, dan metadata. Status utama setup adalah active, inactive, dan deleted. |
+| `cardless.cash_withdrawal_setup_branch` | Many-to-many melalui pasangan `setup_id` dan `branch_id` sebagai PK. Foreign key setup memakai `ON DELETE CASCADE`. |
+| `cardless.t_cash_withdrawal_trx` | UUID, Org ID, customer/bank ref, rekening debit, `amount NUMERIC(18,2)`, mata uang, tanggal, cabang, pengambil dan identitas, remark, state, task, metadata, dan data posting. Kolom bisnis menerima null untuk draft, sedangkan `org_id` dan `trx_status` wajib. |
+| `cardless.t_seq_no_cfg`, `t_seq_no_record` | Aturan dan counter sequence. Counter unik per kode/tanggal pelacakan. Function `sp_get_seq_num` menyediakan alokasi dan menangani benturan insert melalui update. |
+| `t_mobile_ui_nodes` | Hierarki node per screen, parent, key, tipe, urutan, terjemahan JSONB, dan dynamic value key. FK parent memakai cascade delete. |
+
+`t_cash_withdrawal_trx` mengindeks referensi unik, kombinasi organisasi/status, rekening, dan tanggal mulai. Indeks parsial posting pada DDL mencakup `PENDING` dan string `FAILED`. Enum posting saat ini memakai `UNSUCCESSFUL` untuk kegagalan sehingga status tersebut tidak tercakup oleh predikat indeks ini. `sts_cd` merupakan status row, sedangkan `trx_status` mengendalikan lifecycle bisnis penarikan.
+
+## Urutan migrasi Flyway
+
+| Versi | Perubahan |
+| --- | --- |
+| `1.0.0` | Master cabang, setup, relasi setup-cabang, dan constraint organisasi |
+| `1.0.1` | Konfigurasi/counter sequence, function sequence, dan seed `BBO_CASH_WITHDRAWAL_SETUP` |
+| `1.0.2`–`1.0.6` | Tabel ITS transaksi, grup, histori keduanya, dan pengguna transaksi, termasuk partisi terkait |
+| `1.0.7`–`1.0.8` | Pemetaan entitlement dan schema ITS |
+| `1.0.9`–`1.0.11` | Record/item pengguna sementara dan pemetaan record sementara ke workflow |
+| `1.0.12`–`1.0.14` | Service mapping, definisi kondisi template, dan template audit ITS |
+| `1.0.15`–`1.0.16` | Function hitung total dan seleksi record aktual/sementara |
+| `1.0.17`–`1.0.22` | Kolom informasi grup, indeks child dan record/grup, histori hash, serta kode channel/entity |
+| `1.0.23` | Tabel transaksi Cardless dan sequence `BFO_CASH_WITHDRAWAL_TRX` |
+| `1.0.24` | Mapping sinkronisasi grup dan record ITS untuk `CW` versi `v1` |
+| `1.0.25`–`1.0.26` | DDL node mobile dan seed screen `rollover-detail` |
+
+Sumber implementasi dan skema ada pada [bootstrap Spring](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/MsCardlessApplication.java), [entity](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/entity), [POM root](../pom.xml), [POM service](../ms-cardless-svc/pom.xml), dan [migrasi](../config/db.migration/id).
diff --git a/docs/callback-dan-posting.md b/docs/callback-dan-posting.md
new file mode 100644
index 0000000..e9cd296
--- /dev/null
+++ b/docs/callback-dan-posting.md
@@ -0,0 +1,57 @@
+# Callback workflow dan posting teller order
+
+## Konsumsi event transaksi
+
+`CashWithdrawalTrxCallbackListener` adalah listener Kafka terpisah dari callback staff setup. Topik default `ID_OC_WF_CW`. Startup listener dikendalikan `cash-withdrawal.trx.callback.listener.enable`. Event dibaca dari `payload.state.stateName`, `payload.id` (ID task untuk log), dan `payload.detail`. Listener membangun kembali `RequestHeader` dari `requestHeader.headers` dan membersihkan konteks di blok `finally`.
+
+`payload.detail` dikonversi menjadi `CashWithdrawalTrxWorkflowPayloadDTO`. Service mengambil ID transaksi dengan urutan `transactionId`, `postData.id`, lalu `groupDetail.id` bila detail grup berupa map. Jika payload memberikan `orgId`, nilainya harus cocok dengan row. Data tanpa state, tanpa ID yang dapat dipakai, ID tanpa row, dan Org ID yang tidak cocok dilewati atau dicatat sebagai gagal di listener. Listener menangkap exception, mencatat identitas task/state, lalu keluar. Kode ini tidak meminta redelivery atau mengarahkan event ke dead-letter topic. Pengaturan konsumsi efektif tetap mengikuti Kafka dan SDK.
+
+| State | Efek callback |
+| --- | --- |
+| `APPROVAL_IN_PROGRESS` | Dari `PENDING_AUTHORIZATION`, simpan `AUTHORIZED`, tandai posting `PENDING`, lalu jadwalkan posting setelah commit. State lokal lain dilewati. |
+| `APPROVED` | Panggil posting V2, lalu buat audit eksekusi sistem jika posting mengembalikan entity. Baris log yang menyebut state ini no-op berbeda dari isi method. |
+| `REJECTED` | Dari `PENDING_AUTHORIZATION`, ubah ke `REJECTED`. State lain dilewati. |
+| `CANCELLED` | Dari `PENDING_AUTHORIZATION`, ubah ke `CANCELLED`. Row yang sudah `CANCELLED` atau berada pada state lain dilewati. |
+| State lain | Lewati. |
+
+## Jalur posting dan konsistensi
+
+- **Setelah approval-in-progress.** Callback atau submit yang mendapat state ini menjadwalkan `enginePostingService.post` setelah commit. Implementasi juga dapat menjalankan langsung kalau sinkronisasi transaksi tidak aktif. Setelah `post` mengembalikan hasil, service membaca task saat ini. Jika masih `APPROVAL_IN_PROGRESS`, ia mengirim aksi `SUCCESS` sebagai `SYS` dengan versi terbaru serta menyimpan versi yang dikembalikan. Error pada langkah penyelesaian dicatat. Exception dari `post` yang keluar sebelum fungsi itu selesai dapat mencegah transisi `SUCCESS`.
+- **Setelah approved.** Jalur transit sinkron dapat meneruskan `APPROVAL_IN_PROGRESS` ke `SUCCESS` dan membiarkan event `APPROVED` menjalankan posting V2. V2 mengkloning snapshot untuk audit dan menetapkan `PENDING` pada salinan tersebut, kemudian memanggil `post` dalam transaksi baru `REQUIRES_NEW`. Ia mengirim audit sistem setelah hasil kembali.
+- `SUCCESSFUL` menjadi guard posting. Jalur `APPROVED` dapat mencoba lagi untuk status selain `SUCCESSFUL` bila event baru atau duplikat diproses. Service yang tersedia tidak menjadwalkan retry otomatis. Keadaan `AUTHORIZED` + `PENDING` dapat tersisa jika proses berhenti sebelum callback after-commit berjalan. Tidak ada scheduler pemulihan yang ditetapkan di kode Cardless yang diperiksa.
+- Hasil workflow dan Branch API dapat berbeda. Gunakan status row dan posting, selain state task, untuk menentukan apakah teller order sudah siap. Kode memperbarui transaksi workflow dan hasil posting pada jalur serta batas transaksi berbeda. Urutan commit, delivery event, dan efek konkurensi perlu diverifikasi di lingkungan yang terhubung.
+
+## Validasi posting
+
+Posting harus aktif, row tersedia, dan posting belum `SUCCESSFUL`. Entity memerlukan Bank Ref No, rekening debit 1–18 digit dengan jenis `S` atau `D`, dan nominal positif tanpa pecahan. Mata uang debit harus sama dengan mata uang transaksi. Tanggal mulai dan akhir wajib terisi. Tanggal mulai harus hari ini atau setelahnya dan paling lambat pada tanggal akhir. Nama serta identitas pengambil, kode cabang debit, dan cabang pengambilan wajib terisi. Kedua kode cabang harus bernilai selain nol. Kode validasi tanggal lama adalah `01056` untuk start lampau atau melewati end, dan ketidakcocokan mata uang memakai `01549`. Tipe identitas diparse sebagai `ID_CARD`, `DRIVER_LICENSE`, atau `OTHERS`, termasuk label yang didefinisikan enum. Pemetaan ke Branch API adalah `KTP`, `SIM`, dan `LAINNYA`. Source menandai dua kode terakhir sebagai belum terkonfirmasi.
+
+## Kontrak Branch API
+
+`BranchTellerOrderClient` mengirim POST JSON ke path yang dapat dikonfigurasi, dengan default `/depositwithdrawalv3/cashwithdrawal/ProTellerOrderCashWithdrawal`. Client mengisi `ONUserNIK`, `ONUserBranch`, `ONModuleName`, dan `Authorization: Bearer …` dari konfigurasi dan konteks request. Resolver memeriksa nama header yang dikonfigurasi secara berurutan, case-insensitive, dan menghapus prefix Bearer. Bila header kosong, ia dapat memakai nilai fallback yang disediakan konfigurasi. Jika keduanya kosong, posting mencatat kegagalan auth.
+
+| Field payload saat registrasi | Pemetaan |
+| --- | --- |
+| `actionType` | `A` |
+| `bankRef`, `customerRef` | Referensi bank dan pelanggan |
+| `debitAccountNo`, `debitCurrency`, `accountType`, `mcBit`, `branchCode` | Snapshot rekening. Nomor dikonversi ke Long, MC bit kosong menjadi false |
+| `withdrawCurrency`, `withdrawAmount` | Mata uang dan nominal transaksi |
+| `collectingBranch` | ID cabang pengambilan dikonversi ke Integer |
+| `collectorIDType`, `collectorID`, `collectorName` | Jenis, nomor, dan nama pengambil |
+| `startCollectDate`, `endCollectDate` | Tengah malam tanggal lokal, format `yyyy-MM-dd HH:mm:ss.SSS` |
+| `remarks`, `source` | Catatan transaksi dan sumber konfigurasi |
+
+Serializer melewatkan field null. Client memiliki method `validate` (aksi `V` dengan bank ref dan cabang) serta `cancel` (aksi `C` dengan bank ref). Jalur Cardless yang ditelusuri memanggil aksi `A`. Cancel/recall HTTP Cardless mentransisikan workflow.
+
+Client menyimpan HTTP status untuk diagnostik. Untuk JSON object, keberhasilan ditentukan oleh `responseCode` bertipe string bernilai `"200"`. Ia membaca `responseMessage`, `logReff`, dan `traceId`. Body kosong, JSON rusak, atau bentuk selain object menjadi hasil gagal dengan informasi HTTP.
+
+| Hasil | `trxStatus` | `postingStatus` | Pencatatan |
+| --- | --- | --- | --- |
+| Teller order diterima | `READY_FOR_COLLECTION` | `SUCCESSFUL` | Hapus kode/deskripsi gagal, simpan log ref, tambah attempt dan waktu |
+| Client mengembalikan hasil gagal | `SUSPECTED` | `SUSPECTED` | Simpan kode, pesan, log ref, attempt dan waktu |
+| Validasi lokal atau token kosong | `FAILED` | `UNSUCCESSFUL` | Simpan diagnosis, attempt tidak bertambah |
+| Exception saat menyusun/mengirim request atau menangani hasil | `FAILED` | `UNSUCCESSFUL` | Catat `CALL_FAILED` dengan kelas exception, tambah attempt dan waktu |
+| Posting off, row tidak ada, atau sudah sukses | Keluar melalui exception posting | — | Guard menjatuhkan exception, yang dibungkus dengan `60023` dari method publik |
+
+Kode, deskripsi, dan log ref dari respons Branch API dipotong masing-masing maksimal 10, 500, dan 100 karakter. Nomor referensi bank tetap menjadi pengenal transaksi saat hasil posting gagal. Status `READY_FOR_COLLECTION` menandai registrasi teller order berhasil. Perubahan saat teller membayar tunai atau melakukan pembatalan di sistem cabang berada di luar jalur controller dan callback yang tersedia di modul ini.
+
+Rujukan kode ada pada [listener transaksi](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/listener/callback/CashWithdrawalTrxCallbackListener.java), [posting service](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/service/CashWithdrawalEnginePostingService.java), dan [Branch API client](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/integration/branch/BranchTellerOrderClient.java).
diff --git a/docs/inquiry-mobile-dan-advice.md b/docs/inquiry-mobile-dan-advice.md
new file mode 100644
index 0000000..f4d94ab
--- /dev/null
+++ b/docs/inquiry-mobile-dan-advice.md
@@ -0,0 +1,36 @@
+# Inquiry, tampilan mobile, audit, dan advice
+
+## Inquiry web
+
+| Tampilan | Sumber dan pemetaan |
+| --- | --- |
+| Daftar dan detail transaksi | Row `t_cash_withdrawal_trx` milik Org ID pada sesi. Daftar mendukung filter status, rekening debit, dan rentang tanggal mulai. Keduanya memetakan posting status, kode, error, dan log ref. |
+| Task List | `getTaskListDetail(taskListId)` dari Customer Workflow. Service memerlukan task, state, dan detail dari engine, lalu membaca row lokal dari ID transaksi task. Field `detail` diganti entity lokal, tiga field histori task diset null. |
+| Statuses | `transactionRecordGroupId` langsung dipakai sebagai primary key row transaksi. Entity dikonversi ke `CashWithdrawalTrxDTO`. Grup Cardless baru menggunakan ID yang sama. |
+| Advice | ID yang diberikan dipakai untuk lookup grup ITS dan audit, lalu dikirim ke Report. Jalur ini memeriksa organisasi dengan validator SDK. |
+
+## Tampilan mobile berbasis konfigurasi
+
+1. Mobile meminta endpoint `/v1/mobile-cw/task/detail/{taskListId}`. Service mengambil detail task dari Customer Workflow, memeriksa state/detail, lalu mengonversi detail menjadi grup ITS. Ia mengharuskan `groupDetail` berupa map yang membawa string `workflowStatus`. Nilai tersebut menjadi pemeriksaan keberadaan sebelum map layar dibuat.
+2. Service membaca transaksi dari `transactionId` pada task dan mengisi `CWTaskDetailResponse` dengan nominal, status transaksi, rekening dan mata uang, cabang, nama/identitas pengambil, rentang tanggal, referensi, remark, pelaku submit, serta aksi dari workflow. Tanggal format `dd MMM yyyy` menggunakan locale Inggris. Tampilan customer reference memakai Bank Ref No setelah tujuh karakter pertama bila tersedia.
+3. `MobileUiService` membaca node screen `rollover-detail` menurut `sort_order`. Node dengan parent kosong, nol, atau hilang menjadi root. Traversal membentuk object (`OBJECT`), array (`ARRAY`), item teks berlabel (`FIELD`), label (`LABEL`), atau nilai langsung dari data transaksi (`VALUE`). Terjemahan bisa `id`, `zh`, atau default `en`. Pemanggil memasok `sourceCountry` dari header sebagai pemilih terjemahan.
+4. Hasil dikonversi ke `MobileBaseResponse`. Bagian utamanya `header`, `status`, `amount` dengan `items`/opsional `rate`, `sections` berisi kelompok field, dan `footer` berisi caption/aksi. Service menambahkan task ID, transaction record group ID, serta tipe transaksi. Controller membungkus respons dengan `status=SUCCESS`.
+
+Saat kode layar tidak memiliki node, builder mengembalikan null sebelum pemanggil mengisi metadata. Kode saat ini juga memanggil `NumberFormat.format` dengan `currencyCode` bertipe String untuk `amountCcy`, yang dapat menggagalkan pembentukan layar. Enum status mobile `CWApprovalStatus` berbeda dari enum row, sehingga konversi status yang tidak tersedia di enum mobile juga perlu diperiksa. Keberadaan seed, pilihan terjemahan aktual, dan kelengkapan hasil layar bergantung pada data dan runtime.
+
+## Audit trail
+
+- **Setup maintenance.** Library menerima identitas pemilik, remark, dan `preAuditDetail` saat start. Staff task menyimpan metadata pelaku. Mode sinkron memperbarui record ITS dan menyimpan histori saat transisi. Mode callback memakai handler library maintenance.
+- **Aksi customer.** Start dan transit membangun `AuditLogDTO` dengan fungsi `CW`, referensi, ID grup ITS, aktivitas, pemilik/pelaku, remark, waktu, data perangkat, serta snapshot bila tersedia. Transisi awal memakai kode aktivitas new. Aksi SUBMIT berikutnya menggunakan label submit for authorization. Aksi lain memakai pemetaan `AuditLogAction`.
+- **Eksekusi sistem.** Posting V2 pada callback `APPROVED` mengirim audit eksekusi dengan aktor `SYS`. Snapshot sebelum posting membawa `PENDING`. Snapshot setelahnya memakai entity hasil posting.
+- **Pengiriman audit.** Service mengonversi DTO menjadi `AuditLogCreationV2Event`, menambahkan map request header, lalu mengirim JSON ke `kafka.topic.name.audit_log_default_priority_topic` dengan ID grup sebagai message key. Executor asinkron mempertahankan MDC. Producer mencatat hasil future dan menangkap exception pengiriman. Pengiriman berjalan terpisah dari commit aksi. Kode jalur audit/report memiliki log snapshot atau pesan JSON. Gunakan ID korelasi dan metadata yang sudah direduksi saat membagikan diagnostik.
+
+## Pembuatan advice
+
+1. Ambil `RequestHeader` dari atribut servlet dan muat grup ITS. Validasi organisasi dengan `ValidateUtils.validateOrgTransaction`. `groupDetail` wajib ada dan dapat dikonversi.
+2. `AuditLogClient` meminta audit menurut `transaction-group-id` melalui BEI `audit-log-inquiry-by-trx-grp`. Hasil tanpa `content` dipetakan menjadi daftar kosong. Status BEI selain sukses menghasilkan `00102`.
+3. Konversi `groupDetail` ke `CashWithdrawalTrxDTO` dan tambahkan `auditLogDTOList`. Ambil bahasa dari bagian sebelum underscore pada `x-language` dan ubah menjadi huruf kapital. Header dan claim yang diakses langsung oleh pembentuk report harus tersedia.
+4. Buat request dengan UUID, template `CW001`, data transaksi, bahasa, dan parameter `P_USER_ID`, `P_COUNTRY`, `P_PRINTED_BY`, `P_SUBSCRIBER_ID`, `P_SUBSCRIBER_NAME`, `P_PROCESS_ID`, serta `P_USER_CD`. `P_PROCESS_ID` diisi string kosong. Untuk origin JWT `MS`, user ID diturunkan dari subject kapital tanpa tanda hubung. Origin lain memakai access code.
+5. BEI `report-processing` mengembalikan byte hasil report. Status BEI selain sukses menghasilkan `00103`. Service membuat nama `CASH_WITHDRAWAL_REPORT_<nama-organisasi>_<yyyyMMdd>.pdf` dan Base64 hasil. Controller mengembalikan **byte UTF-8 dari teks Base64**. Nama file dibentuk pada DTO internal dan controller tidak menambahkannya ke respons.
+
+Rujukan kode ada pada [CashWithdrawalMobileService](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/service/CashWithdrawalMobileService.java), [MobileUiService](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/service/MobileUiService.java), [AuditLogService](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/service/AuditLogService.java), dan [CashWithdrawalTrxService](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/service/CashWithdrawalTrxService.java).
diff --git a/docs/konfigurasi-dan-operasional.md b/docs/konfigurasi-dan-operasional.md
new file mode 100644
index 0000000..f5d6bab
--- /dev/null
+++ b/docs/konfigurasi-dan-operasional.md
@@ -0,0 +1,97 @@
+# Konfigurasi, error, dan penelusuran
+
+## Sumber konfigurasi dan deployment
+
+- `config/id/local/application.properties` dan `config/id/sit/application.properties` memasok properti aplikasi untuk lingkungan terkait. `ms-cardless-svc/src/main/resources/application.properties` menyediakan konfigurasi bawaan, termasuk Actuator dan Flyway. Dockerfile menyalin `config/id/<env>` ke `config/env/` dalam image runtime dan menunjuk lokasi itu lewat `spring.config.location`.
+- POM mengatur kemasan aplikasi Java 21 sebagai `ms-cardless.jar` pada `target/` root. Image menyalin JAR dan direktori migrasi, memakai runtime Java 21, user non-root, dan zona `Asia/Jakarta`. Values Helm tersedia untuk SIT, UAT, dan dua data center produksi. Status deployment dan properti efektif mengikuti lingkungan masing-masing.
+- Local dan SIT mendeklarasikan port 8080, graceful shutdown dengan fase 20 detik, Hibernate default schema `cardless`, `ddl-auto=none`, dan `open-in-view=false`. Flyway memakai migrasi filesystem `config/db.migration/id` dengan baseline on migrate dan schema Cardless. Actuator mendeklarasikan exposure `info,health,metrics,shutdown,swagger`. Ketersediaan dari jaringan ditentukan oleh konfigurasi runtime.
+- PostgreSQL, Kafka, BEI/SDK, workflow, entitlement, TAC, dan Branch API membutuhkan konfigurasi lingkungan. Endpoint internal, material autentikasi, dan detail koneksi dipasok oleh konfigurasi deployment.
+
+## Flag yang memengaruhi alur
+
+| Properti | Default kode | Local | SIT |
+| --- | --- | --- | --- |
+| `ms.common.cardless.enable-callback-listener` | false | true | true |
+| `maintenance.use-kafka-consumer` / `maintenance.kafka-consumer-start` | Dikelola library | true / true | true / true |
+| `cash-withdrawal.trx.callback.listener.enable` | false | true | true |
+| `cash-withdrawal.trx.callback.topics` | `ID_OC_WF_CW` | `ID_OC_WF_CW` | `ID_OC_WF_CW` |
+| `com.ocbc.cash-withdrawal.trx.posting.enabled` | false | true | true |
+| `com.ocbc.cash-withdrawal.trx.tac.enabled` | true | false | true |
+| `com.ocbc.cash-withdrawal.trx.workflow-type` | `CFO` | `CFO` | `CFO` |
+| `com.ocbc.cash-withdrawal.trx.rule-parameters-enabled` | true | true | true |
+| `com.ocbc.cash-withdrawal.trx.bank-ref-prefix` | `CSWTH` | `CSWTH` | `CSWTH` |
+| `com.ocbc.cash-withdrawal.end-date.timezone` | `Asia/Jakarta` | `Asia/Jakarta` | `Asia/Jakarta` |
+| `com.ocbc.cash-withdrawal.end-date.collection-days` | 1 | 1 | 1 |
+| `com.ocbc.cash-withdrawal.end-date.max-roll-days` | 30 | 30 | 30 |
+| `com.ocbc.cash-withdrawal.end-date.cot.enabled` / `cot.product-name` | true / `RTGS` | true / `RTGS` | true / `RTGS` |
+| `com.ocbc.cash-withdrawal.end-date.cot.fallback-time` | kosong | kosong | kosong |
+| `com.ocbc.cash-withdrawal.end-date.calendar.enabled` | false | false | false |
+| `com.ocbc.cash-withdrawal.end-date.calendar.group-code` / `calendar.country` | `IDPUBLIC` / `id` | `IDPUBLIC` / `id` | `IDPUBLIC` / `id` |
+| `ms-cardless-corp-core-pool-size` / `ms-cardless-corp-max-core-pool-size` | Diinjeksi dari konfigurasi | 10 / 10 | 10 / 10 |
+
+## Binding integrasi
+
+| Integrasi | Pengaturan yang dirujuk |
+| --- | --- |
+| Staff Workflow | BEI `staff-start-workflow`, `staff-transition-workflow`, `staff-tasklist-summary`, dan `staff-tasklist-detail` |
+| Setup Kafka/ITS | `listener.callback.topics.cash_withdrawal_setup`, konfigurasi `maintenance.kafka-configuration.*`, dan `listener.its-strategies.CASH_WITHDRAWAL_SETUP=TransactionRecord` |
+| Customer Workflow | BEI `start-workflow`, `transition-workflow`, `tasklist-summary`, dan `tasklist-detail`. Jalur transit langsung membaca `ms-customer-workflow-transit-url`. |
+| Entitlement | BEI `CustUserEntitlementInquiry` dan aspek pada controller. |
+| Customer Authorization | `com.ocbc.ms.customer.authorization.tac.request.url` dan `com.ocbc.ms.customer.authorization.tac.retrieve.status.url`. Connect/read timeout default 10000/30000 ms pada `com.ocbc.cash-withdrawal.tac.*`. |
+| Calendar Command | BEI `service-availability-products-inquiry`, `service-availability-product-detail`, serta `calendar-group-evaluation` |
+| Branch API | `com.ocbc.cash-withdrawal.branch-api.*` untuk base URL, path, metadata teller, source, nama header token, fallback token, dan timeout. Connect/read default 10000/30000 ms. |
+| Audit dan Report | `kafka.topic.name.audit_log_default_priority_topic`, BEI `audit-log-inquiry-by-trx-grp` dan `report-processing` |
+| Database dan sequence | `spring.datasource.*`, `spring.jpa.*`, `spring.flyway.*`, channel sequence maintenance BBO dan BFO |
+| Kafka | `spring.kafka.*` untuk peran producer/consumer, serialisasi, group, concurrency, offset, dan transport |
+
+Header yang diizinkan oleh client TAC meliputi `x-acc-jwt`, `x-acc-op`, `x-correlation-id`, `x-source-id`, `x-source-country`, `x-source-date-time`, dan `x-business-type`. Client menetapkan JSON untuk `Content-Type` dan `Accept`.
+
+## Katalog kode error
+
+`CardlessErrorCode` mendeklarasikan app code `CARDLESS`. Angka di tabel adalah local code. Status HTTP dan struktur body final mengikuti handler framework/SDK jika exception dilempar. Kode yang dideklarasikan juga mencakup jalur lama dan kode tanpa pemanggil pada controller aktif.
+
+| Kode | Kondisi atau arti |
+| --- | --- |
+| `00001`, `00002` | Task setup atau payload workflow setup tidak ditemukan |
+| `00010` | Setup tidak ditemukan |
+| `00020`, `00021`, `00022` | Org ID, daftar cabang, atau detail setup wajib |
+| `00023`, `00024`, `00025` | `postData` hilang, ID DELETE wajib, atau ID UPDATE wajib |
+| `00026`, `00027` | Org ID sudah ada atau cabang masukan gagal di-resolve |
+| `00028`, `00029` | Setup tertaut task pending atau pengajuan ADD org tertolak karena record yang sudah ada |
+| `00030` | Tanggal mulai penarikan di masa lalu |
+| `00040`, `00041`, `00042` | Transaksi tiada, detail/rekening wajib, atau ID wajib menurut katalog |
+| `00043`, `00044`, `00045` | Mata uang wajib IDR, nominal wajib positif, atau tanggal mulai wajib |
+| `00046`, `00047`, `00048` | Cabang/setup organisasi tidak sesuai, data pengambil wajib, atau tipe identitas invalid |
+| `00049`, `00050`, `00051` | Status tidak memenuhi aksi edit, submit, atau cancel menurut katalog |
+| `00052`, `00053` | Error start/transit workflow menurut katalog. Error SDK dapat keluar pada pemanggilan aktual. |
+| `00054`, `00055`, `00056` | Filter status invalid, TAC gagal, atau request otorisasi gagal |
+| `00057`, `00058`, `00059` | Status checker tidak actionable pada method lama, task tidak cocok, atau aksi checker tak didukung |
+| `00099` | Error teknis atau operasi/aksi yang tidak didukung pada jalur terkait |
+| `00100`, `00101` | Grup ITS tidak ditemukan atau customer ID/UUID organisasi invalid |
+| `00102`, `00103` | Integrasi inquiry audit atau pemrosesan report gagal |
+| `60003` | Organisasi tidak cocok menurut katalog |
+| `60019`, `60020` | Workflow/state atau detail task hilang |
+| `60021`, `60022` | Detail grup kosong atau gagal dibentuk sebagai DTO report |
+| `60023`, `60024` | Error posting dan status posting tidak eligible. Method publik dapat membungkus guard menjadi `60023`. |
+| `900002` | System failure menurut katalog |
+
+Posting menyimpan diagnosis pada row. `01056` dan `01549` menjadi kode validasi posting tertentu. Respons Branch API dapat memasok kode lain. Kesalahan parsing UUID, body checker yang kosong, dan kegagalan runtime juga dapat melewati jalur exception framework tanpa local code khusus.
+
+## Penelusuran menurut gejala
+
+| Gejala | Data yang diperiksa |
+| --- | --- |
+| Cabang tidak muncul | `is_active` pada master, Org ID sesi, status setup `ACTIVE`, dan relasi cabang |
+| Setup tidak bisa diajukan ulang | Setup ID, Org ID unik, `workflow_id`, state staff task, dan pemrosesan event cleanup |
+| Draft atau submit gagal | Status row, customer UUID pada konteks, `debitBranchCode`, validasi data, setup aktif, dan response task |
+| TAC berhenti di challenge | Status downstream, pasangan ID otorisasi, flag TAC, mode Single Access, dan konteks sesi |
+| Tanggal akhir berbeda | Zona clock, Org ID, waktu cut-off, offset hari, dan flag degradasi kalender/cut-off |
+| Task approved tetapi kas belum siap diambil | ID transaksi/grup/task, `trxStatus`, `postingStatus`, attempt, error, Bank Ref No, `postingLogRef`, dan event callback |
+| Audit atau advice belum tersedia | ID grup, delivery audit asinkron, hasil inquiry audit, `x-language`, template `CW001`, dan status BEI report |
+| Detail mobile gagal | Task state dan detail grup, seed `rollover-detail`, format nominal, dan kompatibilitas enum status |
+
+## Verifikasi statis
+
+Source test mencakup draft dan submit, inquiry terikat org, checker, callback, TAC, tanggal dan fallback, Bank Ref No, pembentukan payload cabang setup, posting, resolver token, dan kontrak Branch API. Beberapa test mempertahankan kontrak sebelumnya, termasuk draft tanpa start workflow, checker berdasarkan task ID, pembatalan draft lokal, dan `APPROVED` tanpa posting. Dokumen mengikuti alur controller/service yang terhubung pada kode saat ini.
+
+Startup Spring, keberhasilan binding dan registrasi SDK di lingkungan, penerapan migrasi, otorisasi efektif gateway/SDK, commit bersamaan, delivery Kafka, serta kontrak layanan eksternal perlu dibuktikan saat runtime. Inspeksi untuk dokumentasi ini dilakukan secara statis dengan membaca source, migrasi, konfigurasi yang relevan, dan test source.
diff --git a/docs/setup.md b/docs/setup.md
new file mode 100644
index 0000000..41018e6
--- /dev/null
+++ b/docs/setup.md
@@ -0,0 +1,42 @@
+# Cash Withdrawal Setup
+
+Setup menghubungkan satu Org ID dengan satu atau lebih cabang pengambilan. Setup ditampilkan pada Task List – Maintenance dengan fungsi `Cash Withdrawal Setup`, kode berupa Org ID, deskripsi berupa nama subscriber, jenis operasi, nomor referensi, dan identitas pelaku.
+
+## Cabang dan inquiry
+
+- Master cabang dibaca dari `collection_branch`. `GET /v1/branches` mencari cabang aktif berdasarkan nama dan mengurutkannya menurut nama. Controller yang tersedia menyediakan inquiry master cabang.
+- Inquiry setup menampilkan setup `ACTIVE`, dengan filter Org ID dan nama cabang. Detail berdasarkan ID membaca record tanpa filter status, sehingga status pending atau deleted dapat terlihat jika record ditemukan.
+- Inquiry cabang nasabah mengambil Org ID dari request header, mengharuskan Org ID terisi, dan mengambil daftar cabang dari setup `ACTIVE`. Service mengurutkan cabang menurut nama. Jika setup aktif tidak ada, respons berupa array kosong.
+
+## Buat dan ajukan perubahan
+
+1. `performWorkAction` menganggap request sebagai task baru jika `workflowTaskId` kosong dan `operationType` terisi. Service membentuk ID transaksi maintenance, ID grup, ID task, dan referensi melalui sequence maintenance. Detail request wajib ada.
+2. **ADD.** Service mengharuskan Org ID dan daftar cabang. ID cabang harus cocok dengan master aktif. Org ID yang sudah ada ditolak, termasuk bila row tersimpan berstatus `DELETED`. Service membuat row `INACTIVE` terkait task dan menyimpan relasi cabang. Constraint unik Org ID membantu menangani pengajuan ADD bersamaan.
+3. **UPDATE.** Service mencari setup berdasarkan ID, mengharuskan daftar cabang aktif, dan menolak setup yang sudah memiliki `workflowId`. `preData` adalah snapshot yang tersimpan. `postData` membawa cabang baru dan menggunakan Org ID serta nama subscriber dari record yang ada.
+4. **DELETE.** Service mencari setup berdasarkan ID, menolak setup yang memiliki `workflowId`, lalu membentuk `preData` dan `postData` dari record tersimpan.
+5. Service membungkus snapshot, IDs, referensi, operasi, remark, dan task list pada payload library maintenance. Library memulai staff workflow dan menggunakan payload untuk ITS dan audit, termasuk snapshot sebelum perubahan. Service mengikat `workflowId` pada record UPDATE atau DELETE setelah start berhasil. Setup yang sudah aktif tetap terlihat selama perubahan menunggu approval.
+
+Resolusi cabang memeriksa jumlah master aktif yang ditemukan terhadap jumlah ID masukan. Duplikasi ID dapat gagal pada pemeriksaan ini. `branchIds` dipakai saat perubahan diterapkan, sedangkan `branches` memberi nama untuk tampilan. Payload historis yang hanya membawa ID dapat diisi ulang saat transisi. Cabang historis yang tidak ditemukan tetap membawa ID dengan nama kosong pada hasil pengayaan.
+
+## Transisi dan cleanup
+
+Saat transisi, service membaca task dari staff workflow, mengurai `WorkflowPayloadDTO.detail`, mengharuskan `postData`, memperbarui remark dan pelaku, lalu mengirim aksi dengan versi task yang diambil saat itu. Mode callback dipilih oleh `ms.common.cardless.enable-callback-listener`.
+
+| Kejadian | Perubahan pada setup |
+| --- | --- |
+| Approval ADD | Aktifkan placeholder `INACTIVE`, set cabang/subscriber, dan kosongkan `workflowId`. Setup yang sudah aktif dikembalikan apa adanya. Jika placeholder tidak ada, kode mencoba membuat setup aktif. |
+| Approval UPDATE | Ganti relasi cabang dan kosongkan `workflowId`. |
+| Approval DELETE | Set `DELETED` dan kosongkan `workflowId`. Row setup dan relasinya masih tersimpan. |
+| Callback `REJECTION_IN_PROGRESS` | Hapus row ADD berdasarkan ID di payload. Untuk UPDATE/DELETE, kosongkan `workflowId`. |
+| Callback `CANCELLATION_IN_PROGRESS` / `AUTO_CANCELLATION_IN_PROGRESS` | Jalankan cleanup yang sama jika payload memiliki ID setup. |
+| Callback `RECALL_IN_PROGRESS` / `VERIFICATION_IN_PROGRESS` | Handler default melewati cleanup. Link task tetap tersedia. |
+
+Saat callback aktif, tiga komponen `MaintenanceFlowListenerCallback` memilih event berdasarkan topik, jenis state, dan hasil konversi action payload. Approval menggunakan `APPROVAL_IN_PROGRESS` untuk menerapkan perubahan DB. Pembaruan ITS didelegasikan ke handler dan strategi maintenance. Callback mengembalikan `SUCCESSFUL` atau `SYSTEM_ERROR` kepada library.
+
+Saat callback dinonaktifkan, aksi `APPROVE` menerapkan perubahan langsung setelah pemanggilan workflow dan service memperbarui detail serta histori ITS pada jalur transisi. Cleanup untuk reject/cancel berada di handler callback. Periksa jalur cleanup yang tersedia bila deployment memakai fallback sinkron. Fungsi cleanup memakai ID record dari payload dan tidak mencocokkan versi atau ID workflow sebelum menghapus atau melepas link.
+
+## Bulk delete
+
+Request berupa daftar detail, minimal satu item. Untuk setiap ID, service membuat pengajuan `DELETE` dengan aksi `SUBMIT`. Masing-masing item mendapat task terpisah dan hasil per item. Exception ditangkap per item agar loop dapat melanjutkan. Method bulk membungkus proses dalam satu transaksi Spring dan memanggil service secara internal. Respons per item menggambarkan hasil pemrosesan, sedangkan commit independen tiap item tidak ditetapkan oleh implementasi. Delete efektif setelah approval.
+
+Rujukan kode ada pada [CashWithdrawalSetupService](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/service/CashWithdrawalSetupService.java), [repository setup](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/repository/CashWithdrawalSetupRepo.java), dan [callback maintenance](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/listener/callback).
diff --git a/docs/tanggal-pengambilan.md b/docs/tanggal-pengambilan.md
new file mode 100644
index 0000000..4d0b022
--- /dev/null
+++ b/docs/tanggal-pengambilan.md
@@ -0,0 +1,32 @@
+# Perhitungan tanggal pengambilan
+
+`POST /v1/cash-withdrawal/end-date` menerima body opsional dengan `withdrawalDate` (`yyyy-MM-dd`) dan `branchId` (Long). Tanggal default adalah hari ini menurut `Clock` Cardless. Zona waktunya dapat dikonfigurasi dan defaultnya `Asia/Jakarta`. Tanggal lampau menghasilkan `00030`. `branchId` dibawa kembali pada respons. Aturan cut-off dan kalender memakai pengaturan produk, organisasi, dan grup kalender.
+
+## Langkah perhitungan
+
+1. Jika lookup cut-off aktif, ambil daftar produk service availability dan cari nama atau kode yang cocok tanpa membedakan kapitalisasi. Default produk `RTGS`.
+2. Ambil detail produk. Pilih entri untuk Org ID pada request bila ada. Coba `endTime` lalu `cutOffTime` dari entri organisasi, kemudian urutan yang sama dari entri default. Gunakan waktu valid pertama.
+3. Jika lookup dilewati karena flag off, coba `cot.fallback-time`. Bila lookup aktif tetapi gagal, data kosong, atau tidak ada waktu yang valid, tandai `cutOffSourceDegraded=true` dan coba fallback yang sama. Fallback kosong berarti pergeseran cut-off dilewati.
+4. Bila tanggal permintaan sama dengan hari ini dan waktu sekarang melewati cut-off, geser basis satu hari kalender. Tepat pada cut-off tidak memicu pergeseran. Tanggal mendatang tetap memakai tanggal yang diminta sebagai basis awal.
+5. Geser basis ke hari kerja pada atau setelah tanggal tersebut. Tambahkan `collection-days` sebagai **hari kalender**, lalu normalisasi sekali lagi ke hari kerja. Default offset 1.
+6. Saat kalender aktif, gunakan hasil `isWorkingDay` atau `nextWorkingDay` dari Calendar Command. Jika kalender off, gagal, atau tidak memberikan tanggal yang dapat dipakai, gunakan aturan Sabtu/Minggu dan set `holidaySourceDegraded=true`. Batas `max-roll-days` berlaku pada loop fallback. Jika batas tercapai, service mencatat error dan mengembalikan tanggal hasil iterasi.
+
+Contoh asumsi offset satu hari, kalender akhir pekan, dan hari ini Jumat. Sebelum atau tepat pada cut-off, basisnya Jumat, penambahan menghasilkan Sabtu, dan tanggal akhir jatuh Senin. Setelah cut-off, basis Sabtu dinormalisasi ke Senin, penambahan menghasilkan Selasa, dan tanggal akhir jatuh Selasa.
+
+## Respons
+
+| Field | Arti |
+| --- | --- |
+| `withdrawalDate` | Tanggal permintaan atau hari ini jika kosong |
+| `endDate` | Tanggal akhir setelah perhitungan |
+| `branchId` | ID yang diterima dari body |
+| `cutOffTime` | Cut-off yang dipilih, ditampilkan sebagai `HH:mm` |
+| `afterCutOff` | Pergeseran karena tanggal hari ini dan waktu sudah melewati cut-off |
+| `collectionDays` | Offset hari kalender yang dipakai |
+| `holidayAdjusted` | Set bila kalender memakai `nextWorkingDay` atau fallback menggeser tanggal |
+| `holidaySourceDegraded` | Set bila salah satu normalisasi menggunakan aturan akhir pekan |
+| `cutOffSourceDegraded` | Set bila lookup cut-off yang aktif gagal menemukan waktu valid |
+
+Calendar Command diakses melalui BEI `service-availability-products-inquiry`, `service-availability-product-detail` dengan variabel `guid`, dan `calendar-group-evaluation` dengan `country`, `groupCode`, serta `evalDate` pada tengah malam lokal. Client memakai common headers dan melepas `Content-Type` serta `Host`. Kalkulasi juga dipanggil saat penyimpanan draft jika tanggal mulai diberikan, dan wajib saat SUBMIT.
+
+Rujukan kode ada pada [CashWithdrawalEndDateService](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/service/CashWithdrawalEndDateService.java) dan [CalendarCommandClient](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/integration/calendar/CalendarCommandClient.java).
diff --git a/docs/transaksi.md b/docs/transaksi.md
new file mode 100644
index 0000000..35c4a82
--- /dev/null
+++ b/docs/transaksi.md
@@ -0,0 +1,65 @@
+# Transaksi Cash Withdrawal korporasi
+
+Maker membuat atau mengubah instruksi. Verifier dan authorizer menangani aksi sesuai task yang diberikan Customer Workflow. Produk entitlement dan tipe transaksi workflow adalah `CW`. Status transaksi Cardless, state task, customized status ITS, dan status posting memiliki arti masing-masing. Simpan ID transaksi, `transactionRecordGroupId`, dan `workflowTaskId` dari respons sesuai kebutuhan layar atau aksi.
+
+## Save dan edit
+
+1. `SAVE` tanpa ID membuat row `ACTIVE` dengan `trxStatus=SAVED`. `SAVE` atau `EDIT` dengan ID mencari transaksi milik organisasi dari sesi dan mensyaratkan `SAVED`. Cabang implementasi tanpa ID pada `EDIT` juga mencoba membuat row, sebelum tahap pemetaan aksi.
+2. Detail yang bernilai null mempertahankan nilai tersimpan. String bidang transaksi dipangkas. String kosong pada bidang yang dipangkas dapat mengosongkan nilai. Mata uang disalin ke mata uang transaksi dan debit dalam huruf kapital. Nama cabang diambil dari master aktif. Jika tanggal mulai diberikan, service mencoba menghitung tanggal akhir. Kegagalan pada tahap ini mengosongkan tanggal akhir.
+3. Implementasi membuat atau memuat grup ITS, lalu memulai atau mentransisikan customer workflow. Task ID dan versi dikaitkan ke row Cardless.
+4. DDL mengizinkan draft parsial. Saat membangun grup baru, kode memanggil `debitBranchCode.toString()` dan membutuhkan customer ID dari header yang dapat diparse sebagai UUID. Detail draft tanpa kode cabang debit dapat gagal di tahap grup. Pemetaan aksi yang mengisi status awal grup hanya menerima `SAVE`, `SUBMIT`, dan `SINGLE_ACCESS`. `EDIT` melalui pembuatan grup atau pemetaan resubmit dapat berhenti pada aksi yang tidak didukung.
+
+## Submit, referensi, dan grup ITS
+
+1. Jika Single Access dan TAC aktif, service memproses otorisasi sebelum menulis transaksi. Respons challenge mengakhiri request saat itu. Setelah status sukses, action workflow berubah menjadi `SINGLE_ACCESS`. Jika TAC dinonaktifkan, implementasi tetap memakai `SUBMIT`, sambil meneruskan penanda Single Access ke detail grup.
+2. Tanpa ID, SUBMIT membuat row baru. Dengan ID, hanya row `SAVED` milik organisasi yang dapat disubmit. Service menggabungkan detail masukan.
+3. Validasi submit mengharuskan rekening debit terisi, mata uang IDR, nominal positif, tanggal mulai, cabang yang tercantum pada setup aktif organisasi, nama pengambil, jenis identitas, dan nomor identitas. Perhitungan tanggal menolak tanggal lampau. Ketentuan Branch API seperti jenis rekening dan nominal bulat diperiksa lagi pada posting.
+4. Server menghitung ulang `endDate` memakai tanggal mulai dan cabang pada entity. Bank Ref No yang kosong diisi menggunakan format `<sourceCountry><prefix><yyMMdd><urutan>`, misalnya `IDCSWTH30010800001`. Prefix default `CSWTH`. Konfigurasi sequence `BFO_CASH_WITHDRAWAL_TRX` bersifat harian, lima digit, 1–99999, tanpa rollover. Generator memakai zona default JVM untuk bagian tanggal.
+5. Row disimpan sebagai `PENDING_AUTHORIZATION`. Grup ITS baru memakai ID row Cardless sebagai ID grup, tipe `CW`, customer type `CORPORATE`, schema `v1`, detail `CashWithdrawalTrxDTO`, dan satu child record dengan detail request. `groupDetail` membawa data rekening, nominal, tanggal nilai, konteks organisasi, dan status.
+6. Start menggunakan customer workflow SDK, tipe setup default `CFO`, operasi `ADD`, aksi yang dipilih, ID transaksi, dan grup ITS sebagai detail. Rule parameters opsional membawa `TA`, `CURRENCY=IDR`, dan `accessProfileCode` berisi negara sumber. `skip_event_callback` dikirim sebagai string `"false"` untuk Single Access dan `"true"` untuk start lainnya.
+7. Service mengikat ID/versi task. Jika state yang diterima pada submit adalah `APPROVAL_IN_PROGRESS`, service menulis `AUTHORIZED` dan menjadwalkan posting setelah commit. Lihat [callback dan posting](callback-dan-posting.md).
+
+Resubmit terdeteksi saat detail, `transactionRecordGroupId`, `workflowTaskId`, dan `workflowStatus` terisi. Service memuat grup, memperbarui detail ITS dan rekening, memastikan task yang diberikan mengacu ke ID transaksi, lalu melakukan transit. Jika hanya ID grup yang diberikan, service memuat grup tersebut. Versi transit bersumber dari detail grup yang tersimpan. Start/transit eksternal berlangsung dalam aksi yang transaksional secara lokal. Keberhasilan remote diikuti kegagalan commit lokal dapat meninggalkan perbedaan status antara workflow dan DB.
+
+## TAC dan aksi checker
+
+`CashWithdrawalTrxAuthService` dipakai untuk maker Single Access dan checker `AUTH_APPROVE` saat konfigurasi TAC aktif.
+
+- **Minta challenge.** Jika `authorizationId` kosong, gunakan `authorizationTransactionId` masukan atau buat UUID. Request ke Customer Authorization membawa ID tersebut, `otpHashField` dengan produk `CW` dan ID, serta data produk Cash Withdrawal dan referensi bila tersedia. Referensi maker berasal dari request pada tahap challenge. Checker memakai Bank Ref No pada transaksi yang dimuat.
+- **Verifikasi.** Jika `authorizationId` ada, kirim ID otorisasi beserta ID transaksi otorisasi ke retrieve status. Untuk ID dengan prefix `wf_`, kode menambahkan JWT subject sebelum pengiriman. Keputusan memakai status layanan otorisasi. `SUCCESS` melanjutkan aksi. `FAILED` menghasilkan kode `00055`. Status lainnya mengembalikan data challenge yang tersedia. Body downstream kosong atau challenge tanpa data menghasilkan `00056`.
+- **Transisikan.** Controller checker memakai `POST /v1/cash-withdrawal/transactions/actions/transit/{actionType}` dan memanggil `performCheckerActionV2`. Service menerima `AUTH_APPROVE`, `AUTH_REJECT`, `APPROVE`, dan `REJECT`. Ia membaca transaksi dan grup memakai ID grup, memproses TAC jika berlaku, mentransisikan task melalui grup, lalu memuat transaksi dari ID task hasil transit. Aksi selain `AUTH_APPROVE` pada checker melewati TAC.
+
+Source masih punya `performCheckerAction` dengan argumen UUID task, validasi organisasi lokal, status `PENDING_AUTHORIZATION`, serta state `PENDING_APPROVAL` atau `PENDING_VERIFICATION`. Test checker mengacu pada method tersebut. Controller memanggil implementasi V2.
+
+## Cancel, recall, dan hasil transisi
+
+CANCEL dan RECALL menggunakan `transactionRecordGroupId`. Service memuat grup ITS, mengirim aksi workflow, lalu mencari transaksi lewat ID task dari respons. Validitas transisi mengikuti state dan aturan engine. CANCEL/RECALL melewati jalur transit yang sama dengan aksi checker dan resubmit. Komentar lama dan test source mencakup pembatalan draft lokal. Implementasi controller saat ini meneruskan kedua aksi ke workflow.
+
+`CustomerWorkflowService` melakukan POST transit langsung dengan detail grup, task ID/versi, dan login ID dari sesi. Ia melepas header `Host`. Ia mengatur `skip_event_callback` ke `"true"` pada transisi biasa dan `"false"` pada `SUCCESS`. `WorkflowTransitService` meneruskan `APPROVAL_IN_PROGRESS` ke `SUCCESS` segera di jalur ini. Service mencatat audit, memperbarui detail dan customized status grup/record, serta menyimpan hasil ITS melalui command update root.
+
+| State hasil transit | Status row Cardless dari jalur sinkron | Status generik grup/record yang dipetakan |
+| --- | --- | --- |
+| `DRAFT`, `PENDING_APPROVAL` | Enum dengan nama state yang sama | `PROCESSING` |
+| `PENDING_VERIFICATION` | `PENDING_VERIFICATION` | Mengikuti nilai sebelumnya |
+| `RECALLED` | `RECALLED` | `PENDING` |
+| `REJECTED` | `REJECTED` | `INACTIVE` |
+| `CANCELLED` | `DELETED` | `CANCELLED` |
+| `APPROVED` | `AUTHORISED` | `SUCCESSFUL` |
+
+Jalur sinkron tersebut menulis status row dari state workflow dengan pengecualian di atas. Handler Kafka menggunakan aturan terpisah, termasuk ejaan `AUTHORIZED` dan state `CANCELLED`. Submit atas row existing tetap mengharuskan `SAVED`. Ketersediaan resubmit untuk state hasil recall atau reject perlu dilihat dari konfigurasi dan respons workflow aktual. State dari engine harus sesuai nama enum yang dikenali pada jalur pembaruan ITS.
+
+Service transit memanggil workflow sebelum memetakan aksi untuk audit. `AuditLogAction` memiliki `AUTH_APPROVE`, `AUTH_REJECT`, dan `REJECT`, sedangkan `APPROVE` tidak tercantum sebagai nama enum. Jalur verifier `APPROVE` dapat gagal pada pemetaan audit setelah pemanggilan workflow, sebelum pembaruan grup terakhir.
+
+## Arti nilai status
+
+| Lapisan | Nilai yang dipakai |
+| --- | --- |
+| Penyimpanan awal | `SAVED` pada draft dan `PENDING_AUTHORIZATION` pada submit |
+| Callback | `AUTHORIZED`, `REJECTED`, atau `CANCELLED` menurut state dan guard event |
+| Hasil teller order | `READY_FOR_COLLECTION`, `SUSPECTED`, atau `FAILED` |
+| Posting | `PENDING`, `SUCCESSFUL`, `SUSPECTED`, atau `UNSUCCESSFUL`. Nilai bisa kosong sebelum posting. |
+| State tambahan pada enum transaksi | `DRAFT`, `EXPIRED`, `APPROVED`, `AUTHORISED`, `PENDING_APPROVAL`, `PENDING_VERIFICATION`, `RECALLED`, `SUCCESS`, `PENDING_CUTOFF`, `APPROVAL_IN_PROGRESS`, dan `DELETED` |
+
+Customized status ITS bisa memakai label seperti `SAVED` untuk `DRAFT`, `PENDING AUTHORISATION` untuk `PENDING_APPROVAL` atau `PENDING_AUTHORIZATION`, `RETURNED BY AUTHORISER` untuk `REJECTED`, `DELETED` untuk `CANCELLED`, serta `UNSUCCESSFUL` untuk `FAILED`. Label tampilan ITS berbeda dari value enum yang disimpan pada row dan dipakai filter API.
+
+Rujukan kode ada pada [CashWithdrawalTrxService](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/service/CashWithdrawalTrxService.java), [WorkflowTransitService](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/service/WorkflowTransitService.java), dan [CustomerWorkflowProcessService](../ms-cardless-svc/src/main/java/com/ocbc/ms/cardless/service/CustomerWorkflowProcessService.java).
````
